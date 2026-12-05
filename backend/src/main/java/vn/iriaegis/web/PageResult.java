package vn.iriaegis.web;

import java.util.List;

public record PageResult<T>(List<T> items, long total, int limit, int offset) {}
