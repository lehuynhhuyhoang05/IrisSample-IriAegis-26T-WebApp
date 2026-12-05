from __future__ import annotations

import argparse
import json
import os
import sys
import time
from pathlib import Path

import numpy as np
import psycopg

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_OUT = ROOT / "ai" / "eval" / "results" / "systems_pgvector_benchmark.json"
LFW_CACHE = ROOT / "ai" / "eval" / ".cache" / "lfw_embeddings.npz"


def _load_db_password() -> str:
    env_pw = os.getenv("DATABASE_PASSWORD")
    if env_pw:
        return env_pw.strip()
    env_file = ROOT / "infra" / ".env"
    if env_file.exists():
        for line in env_file.read_text(encoding="utf-8").splitlines():
            if line.startswith("DATABASE_PASSWORD="):
                return line.split("=", 1)[1].strip()
    raise RuntimeError("DATABASE_PASSWORD not found in environment or infra/.env")


def _connect(dbname: str, autocommit: bool = False) -> psycopg.Connection:
    pw = _load_db_password()
    host = os.getenv("PGHOST", "127.0.0.1")
    port = int(os.getenv("PGPORT", "5433"))
    user = os.getenv("PGUSER", "iriaegis")
    return psycopg.connect(
        host=host,
        port=port,
        dbname=dbname,
        user=user,
        password=pw,
        autocommit=autocommit,
    )


def _generate_clustered_vectors(
    n_corpus: int, n_queries: int, seed: int = 42
) -> tuple[np.ndarray, np.ndarray]:
    rng = np.random.default_rng(seed + n_corpus)
    if LFW_CACHE.exists():
        data = np.load(LFW_CACHE, allow_pickle=False)
        valid = data["valid_mask"].astype(bool)
        base = data["emb_arcface"][valid].astype(np.float32)
    else:
        n_anchors = min(1000, max(64, n_corpus // 10))
        base = rng.standard_normal((n_anchors, 512), dtype=np.float32)
        base /= np.linalg.norm(base, axis=1, keepdims=True) + 1e-12

    idx = rng.integers(0, len(base), size=n_corpus)
    noise = rng.normal(0.0, 0.08, size=(n_corpus, 512)).astype(np.float32)
    corpus = base[idx] + noise
    corpus /= np.linalg.norm(corpus, axis=1, keepdims=True) + 1e-12

    # Build realistic queries: 50% near-neighbors (simulating genuine faces), 50% cross-cluster
    q_idx = rng.integers(0, n_corpus, size=n_queries)
    q_noise = rng.normal(0.0, 0.06, size=(n_queries, 512)).astype(np.float32)
    queries = corpus[q_idx] + q_noise
    queries /= np.linalg.norm(queries, axis=1, keepdims=True) + 1e-12
    return corpus.astype(np.float32), queries.astype(np.float32)


def _format_pgvector(vec: np.ndarray) -> str:
    return "[" + ",".join(f"{float(v):.6f}" for v in vec) + "]"


def _latency_summary(samples_ms: list[float]) -> dict[str, float]:
    arr = np.asarray(samples_ms, dtype=np.float64)
    return {
        "n_queries": int(arr.size),
        "mean_ms": round(float(np.mean(arr)), 3),
        "p50_ms": round(float(np.percentile(arr, 50)), 3),
        "p95_ms": round(float(np.percentile(arr, 95)), 3),
        "p99_ms": round(float(np.percentile(arr, 99)), 3),
    }


def _recall_at_k(approx_ids: list[int], exact_ids: list[int], k: int = 10) -> float:
    if not exact_ids:
        return 1.0
    exact_set = set(exact_ids[:k])
    return len(set(approx_ids[:k]) & exact_set) / float(min(k, len(exact_set)))


def benchmark_scale(
    n_corpus: int,
    n_queries: int,
    ef_searches: list[int],
    dbname: str,
) -> dict:
    print(f"\n[pgvector] Scale N={n_corpus:,} (queries={n_queries})...", flush=True)
    corpus, queries = _generate_clustered_vectors(n_corpus, n_queries)
    query_literals = [_format_pgvector(q) for q in queries]

    # Ground-truth top-10 & NumPy O(N*D) scan timing
    gt_top10: list[list[int]] = []
    numpy_ms: list[float] = []
    # Warmup NumPy
    _ = corpus @ queries[0]
    for q in queries:
        t0 = time.perf_counter()
        sims = corpus @ q
        top_idx = np.argpartition(-sims, min(10, n_corpus) - 1)[:10]
        top_idx = top_idx[np.argsort(-sims[top_idx])]
        numpy_ms.append((time.perf_counter() - t0) * 1000.0)
        gt_top10.append([int(i) for i in top_idx])

    with _connect(dbname) as conn:
        with conn.cursor() as cur:
            cur.execute("DROP TABLE IF EXISTS bench_embeddings;")
            cur.execute(
                """
                CREATE TABLE bench_embeddings (
                    id INT PRIMARY KEY,
                    embedding_vec vector(512) NOT NULL
                );
                """
            )
            conn.commit()

            t_load0 = time.perf_counter()
            with cur.copy("COPY bench_embeddings (id, embedding_vec) FROM STDIN") as copy:
                for row_id in range(n_corpus):
                    copy.write_row((row_id, _format_pgvector(corpus[row_id])))
            conn.commit()
            cur.execute("ANALYZE bench_embeddings;")
            conn.commit()
            load_sec = time.perf_counter() - t_load0

            # Measure Exact Sequential Scan before index creation
            exact_n = min(n_queries, 30 if n_corpus >= 100000 else n_queries)
            exact_ms: list[float] = []
            # Warmup 2 queries
            for q_lit in query_literals[:2]:
                cur.execute(
                    "SELECT id FROM bench_embeddings ORDER BY embedding_vec <=> %s::vector LIMIT 10;",
                    (q_lit,),
                )
                cur.fetchall()
            for q_lit in query_literals[:exact_n]:
                t0 = time.perf_counter()
                cur.execute(
                    "SELECT id FROM bench_embeddings ORDER BY embedding_vec <=> %s::vector LIMIT 10;",
                    (q_lit,),
                )
                cur.fetchall()
                exact_ms.append((time.perf_counter() - t0) * 1000.0)
            conn.commit()

            # Build HNSW index (m=16, ef_construction=64) matching Flyway V16
            t_idx0 = time.perf_counter()
            cur.execute(
                """
                CREATE INDEX idx_bench_hnsw
                ON bench_embeddings
                USING hnsw (embedding_vec vector_cosine_ops)
                WITH (m = 16, ef_construction = 64);
                """
            )
            conn.commit()
            index_build_sec = time.perf_counter() - t_idx0

            cur.execute(
                """
                SELECT pg_relation_size('bench_embeddings') AS table_bytes,
                       pg_relation_size('idx_bench_hnsw') AS index_bytes;
                """
            )
            table_bytes, index_bytes = cur.fetchone()

            hnsw_results: dict[str, dict] = {}
            for ef in ef_searches:
                cur.execute(f"SET LOCAL hnsw.ef_search = {int(ef)};")
                for q_lit in query_literals[:3]:
                    cur.execute(
                        "SELECT id FROM bench_embeddings ORDER BY embedding_vec <=> %s::vector LIMIT 10;",
                        (q_lit,),
                        prepare=True,
                    )
                    cur.fetchall()

                lat_ms: list[float] = []
                recalls: list[float] = []
                for q_lit, gt in zip(query_literals, gt_top10):
                    t0 = time.perf_counter()
                    cur.execute(
                        "SELECT id FROM bench_embeddings ORDER BY embedding_vec <=> %s::vector LIMIT 10;",
                        (q_lit,),
                        prepare=True,
                    )
                    rows = [r[0] for r in cur.fetchall()]
                    lat_ms.append((time.perf_counter() - t0) * 1000.0)
                    recalls.append(_recall_at_k(rows, gt, k=10))
                conn.commit()
                stats = _latency_summary(lat_ms)
                stats["recall_at_10"] = round(float(np.mean(recalls)), 4)
                hnsw_results[f"ef_search_{ef}"] = stats

            cur.execute("DROP TABLE IF EXISTS bench_embeddings;")
            conn.commit()

    return {
        "corpus_size": n_corpus,
        "load_sec": round(load_sec, 3),
        "index_build_sec": round(index_build_sec, 3),
        "table_mb": round(table_bytes / (1024 * 1024), 2),
        "hnsw_index_mb": round(index_bytes / (1024 * 1024), 2),
        "numpy_linear": _latency_summary(numpy_ms),
        "pg_exact_scan": _latency_summary(exact_ms),
        "pg_hnsw": hnsw_results,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Benchmark pgvector HNSW vs sequential scan scaling")
    parser.add_argument("--scales", default="100,10000,100000")
    parser.add_argument("--queries", type=int, default=100)
    parser.add_argument("--ef-searches", default="32,64,128")
    parser.add_argument("--out", default=str(DEFAULT_OUT))
    args = parser.parse_args()

    scales = [int(x.strip()) for x in args.scales.split(",") if x.strip()]
    ef_searches = [int(x.strip()) for x in args.ef_searches.split(",") if x.strip()]
    bench_db = "iriaegis_bench"

    with _connect("postgres", autocommit=True) as admin:
        with admin.cursor() as cur:
            cur.execute(f"DROP DATABASE IF EXISTS {bench_db};")
            cur.execute(f"CREATE DATABASE {bench_db} OWNER iriaegis;")

    try:
        with _connect(bench_db, autocommit=True) as conn:
            with conn.cursor() as cur:
                cur.execute("CREATE EXTENSION IF NOT EXISTS vector;")
                cur.execute("SELECT extversion FROM pg_extension WHERE extname = 'vector';")
                pgvector_version = cur.fetchone()[0]

        results = [
            benchmark_scale(scale, args.queries, ef_searches, bench_db)
            for scale in scales
        ]
        payload = {
            "pgvector_version": pgvector_version,
            "dim": 512,
            "index": {"type": "hnsw", "opclass": "vector_cosine_ops", "m": 16, "ef_construction": 64},
            "scales": results,
        }
        out_path = Path(args.out)
        out_path.parent.mkdir(parents=True, exist_ok=True)
        out_path.write_text(json.dumps(payload, indent=2), encoding="utf-8")
        print(f"\n[pgvector] Saved benchmark report -> {out_path}")
        for r in results:
            ef64 = r["pg_hnsw"]["ef_search_64"]
            print(
                f"  N={r['corpus_size']:>7,}: exact P50={r['pg_exact_scan']['p50_ms']:>7.3f}ms | "
                f"HNSW(ef=64) P50={ef64['p50_ms']:>6.3f}ms P95={ef64['p95_ms']:>6.3f}ms "
                f"Recall@10={ef64['recall_at_10']:.4f} | idx={r['hnsw_index_mb']}MB"
            )
    finally:
        with _connect("postgres", autocommit=True) as admin:
            with admin.cursor() as cur:
                cur.execute(f"DROP DATABASE IF EXISTS {bench_db};")
    return 0


if __name__ == "__main__":
    sys.exit(main())
