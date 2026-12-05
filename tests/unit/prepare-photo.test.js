import assert from 'node:assert/strict'
import test from 'node:test'
import {
  computeScaledSize,
  detectMagicMime,
  formatBytes,
  isSupportedImageFile,
  prepareFacePhoto,
} from '../../frontend/src/shared/prepare-photo.js'

test('formatBytes formats bytes, KB, and MB clearly', () => {
  assert.equal(formatBytes(512), '512 B')
  assert.equal(formatBytes(245 * 1024), '245 KB')
  assert.equal(formatBytes(8.5 * 1024 * 1024), '8.5 MB')
})

test('detectMagicMime distinguishes true JPEG, PNG, and other formats', () => {
  assert.equal(detectMagicMime(new Uint8Array([0xff, 0xd8, 0xff, 0xe0]).buffer), 'image/jpeg')
  assert.equal(
    detectMagicMime(new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]).buffer),
    'image/png'
  )
  // WebP RIFF header
  assert.equal(detectMagicMime(new Uint8Array([0x52, 0x49, 0x46, 0x46]).buffer), '')
})

test('computeScaledSize scales oversized dimensions proportionally while preserving small ones', () => {
  assert.deepEqual(computeScaledSize(800, 600, 1600), { width: 800, height: 600, scaled: false })
  assert.deepEqual(computeScaledSize(4000, 3000, 1600), { width: 1600, height: 1200, scaled: true })
  assert.deepEqual(computeScaledSize(3000, 4800, 1600), { width: 1000, height: 1600, scaled: true })
})

test('isSupportedImageFile accepts image MIME types and image extensions, rejects non-images', () => {
  assert.equal(isSupportedImageFile({ type: 'image/jpeg', name: 'portrait.jpg' }), true)
  assert.equal(isSupportedImageFile({ type: 'image/webp', name: 'portrait.webp' }), true)
  assert.equal(isSupportedImageFile({ type: '', name: 'photo.JPG' }), true)
  assert.equal(isSupportedImageFile({ type: 'application/pdf', name: 'doc.pdf' }), false)
})

test('prepareFacePhoto rejects non-image, empty, and >25MB files with Vietnamese guidance', async () => {
  await assert.rejects(
    () => prepareFacePhoto({ type: 'application/pdf', name: 'a.pdf', size: 100 }),
    /Chỉ hỗ trợ tệp ảnh/
  )
  await assert.rejects(
    () => prepareFacePhoto({ type: 'image/jpeg', name: 'a.jpg', size: 0 }),
    /Tệp ảnh trống/
  )
  await assert.rejects(
    () => prepareFacePhoto({ type: 'image/jpeg', name: 'huge.jpg', size: 30 * 1024 * 1024 }),
    /dưới 25 MB/
  )
})
