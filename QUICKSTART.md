# Quick Start Guide - In-Memory Cache POC

## Get Started in 5 Minutes

This guide gets you up and running with the in-memory cache POC in the fastest way possible.

### Prerequisites
- Java 17+
- Maven 3.6+
- 1-2GB RAM

### Quick Start Commands

```bash
# 1. Navigate to project
cd in-memory-cache-poc

# 2. Build the project
mvn clean package

# 3. Run the application
java -Xms1g -Xmx2g -jar target/cachepoc-0.0.1-SNAPSHOT.jar
```

### Expected Output

```
[main] INFO c.e.cachepoc.CachePocApplication - Started CachePocApplication in 3.XXX seconds
[main] INFO c.e.c.db.DbInitializer - Database is empty. Starting population with 50000 records
[main] INFO c.e.c.db.DbInitializer - Population progress: 10000 / 50000 records created
...
[main] INFO c.e.c.db.DbInitializer - Population progress: 50000 / 50000 records created
```

**Total startup time: ~30 seconds**

### Verify It's Running

Open in browser:
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **Cache Status**: http://localhost:8080/api/cache/status

### API Quick Reference

| Endpoint | Method | Purpose |
|----------|--------|---------|
| `/api/items/{id}` | GET | Get item by ID (from cache or DB) |
| `/api/items?limit=100` | GET | Get first N items from cache |
| `/api/cache/status` | GET | View cache statistics |
| `/api/cache/refresh` | POST | Trigger background refresh |
| `/api/cache/swap` | POST | Swap secondary cache to primary |

### Example Requests

**Get single item (measures latency):**
```bash
curl http://localhost:8080/api/items/25000
```

**Check cache status:**
```bash
curl http://localhost:8080/api/cache/status
```

**Trigger refresh:**
```bash
curl -X POST http://localhost:8080/api/cache/refresh
```

### What You See

✅ **Primary cache**: 50,000 items loaded at startup
✅ **Fast reads**: <10ms per item from cache
✅ **Atomic swap**: Refresh secondary cache in background without downtime
✅ **REST API**: Full control via HTTP endpoints
✅ **Swagger UI**: Interactive API documentation

### Configuration

Edit `src/main/resources/application.yml` to customize:
- `db.populate.count`: Number of records (default: 50,000)
- `db.populate.batch-size`: Insert batch size (default: 10,000)
- `cache.refresh.schedule-cron`: Refresh schedule (default: every 30 min)
- `cache.swap.auto`: Auto-swap when ready (default: false)

### Build Variants

**For Performance Demo:**
```bash
java -Xms1g -Xmx2g -jar target/cachepoc-0.0.1-SNAPSHOT.jar
```

**For Development/Testing:**
```bash
java -Xms512m -Xmx1g -jar target/cachepoc-0.0.1-SNAPSHOT.jar \
  --db.populate.count=10000
```

**For CI/CD Pipeline:**
```bash
java -Xms2g -Xmx4g -jar target/cachepoc-0.0.1-SNAPSHOT.jar \
  --cache.swap.auto=true \
  --logging.level.com.example.cachepoc=DEBUG
```

### Troubleshooting

| Issue | Solution |
|-------|----------|
| **OutOfMemory Error** | Increase `-Xmx` (e.g., `-Xmx4g`) or reduce record count |
| **Port 8080 in use** | Change port: `--server.port=8081` |
| **Slow startup** | Startup includes 50K record insertion; this is expected (~30 sec) |
| **Can't connect to localhost:8080** | Check if app is still loading; watch logs for "Started" message |

### Next Steps

1. **Explore the API**: Open http://localhost:8080/swagger-ui.html
2. **Run Postman Collection**: Import `postman_collection.json` into Postman
3. **Read Full Docs**: See `README.md` for complete architecture and examples
4. **Measure Performance**: Use Swagger to compare DB vs cache latency

### Performance Demo

```bash
# 1. Get item from cache (~5ms)
curl http://localhost:8080/api/items/25000

# 2. Trigger background refresh
curl -X POST http://localhost:8080/api/cache/refresh

# 3. Watch status while refreshing
curl http://localhost:8080/api/cache/status

# 4. Swap when ready
curl -X POST http://localhost:8080/api/cache/swap

# 5. Performance is unchanged - atomic swap, no downtime!
```

---

**You're ready!** Open http://localhost:8080/swagger-ui.html to start. ✅


