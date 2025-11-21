# ⚡ DEMO QUICK REFERENCE - One-Page Cheat Sheet

## PRE-DEMO (Do 15 Minutes Before)

```bash
# 1. Clean old data
Remove-Item -Path "cachepoc-db.*" -Force -ErrorAction SilentlyContinue

# 2. Start app
java -Xms1g -Xmx2g -jar target/cachepoc-0.0.1-SNAPSHOT.jar

# 3. Wait for logs showing "cache loaded"
# 4. Open browser: http://localhost:8080/swagger-ui.html
```

---

## DEMO PART 1: VERIFICATION (5 min)

### Step 1: Check Status
**Endpoint**: `GET /api/cache/status`

**Show**:
- `primaryCacheSize: 50000` ✅
- `secondaryCacheSize: 0` ✅
- `isLoading: false` ✅

### Step 2: Query Item
**Endpoint**: `GET /api/items/25000`

**Show**:
- `servedFrom: "cache"` ✅
- `responseTimeMs: 3` ✅ (fast!)

---

## DEMO PART 2: CACHE REFRESH (8 min)

### Step 1: Current Status (1 min)
```
Primary: 50,000 (serving traffic)
Secondary: Empty (ready to load)
```

### Step 2: Trigger Refresh (1 min)
**Endpoint**: `POST /api/cache/refresh`

**Say**: "Refresh started in background"

### Step 3: Monitor Progress (5 min)
**Endpoint**: `GET /api/cache/status` - run repeatedly

**Watch**:
- `isLoading: true` ✅
- `secondaryCacheSize: 10000 → 20000 → ... → 50000` ✅
- Takes ~10-15 seconds

**Meanwhile**: Query `/api/items/12000` to show traffic still works ✅

### Step 4: Completion
```
Secondary: 50000 ✅
isLoading: false ✅
Ready to swap!
```

---

## DEMO PART 3: ATOMIC SWAP (10 min)

### Step 1: Before Swap (1 min)
**Endpoint**: `GET /api/cache/status`

**Screenshot**:
- `lastSwapTime: "2025-11-20T20:05:25"` (old timestamp)

### Step 2: Query Before (1 min)
**Endpoint**: `GET /api/items/25000`

**Note**: 
- Response time: 3ms
- Data version: created "2025-11-20T20:05:15"

### Step 3: EXECUTE SWAP (1 min)
**Endpoint**: `POST /api/cache/swap`

**Say**: "Atomic swap happening NOW..."

### Step 4: Verify Swap (2 min)
**Endpoint**: `GET /api/cache/status`

**Check**:
- `lastSwapTime: "2025-11-20T20:06:30"` ✅ (NEW timestamp!)

### Step 5: Query After (2 min)
**Endpoint**: `GET /api/items/25000`

**Show**:
- Same data ✅
- Same fast response ✅
- No downtime ✅

### Step 6: Concurrent Requests (2 min)
**Endpoint**: Execute `/api/items/{id}` 5 times with different IDs

**Show**: All fast, all working, no errors ✅

---

## KEY MESSAGES

| Moment | Message |
|--------|---------|
| **Start** | "Production-grade atomic cache refresh pattern" |
| **During Refresh** | "Background loading - traffic uninterrupted" |
| **During Swap** | "Atomic swap - old primary becomes new secondary" |
| **After Swap** | "Transparent swap - clients see no disruption" |
| **End** | "Zero downtime, consistent data, 30x performance" |

---

## CURL COMMANDS (If Needed)

```bash
# Get cache status
curl http://localhost:8080/api/cache/status

# Get single item
curl http://localhost:8080/api/items/25000

# Trigger refresh
curl -X POST http://localhost:8080/api/cache/refresh

# Swap caches
curl -X POST http://localhost:8080/api/cache/swap
```

---

## EXPECTED RESPONSES

**Cache Status**:
```json
{
  "primaryCacheSize": 50000,
  "secondaryCacheSize": 0 or 50000,
  "isLoading": false or true,
  "lastSwapTime": "timestamp"
}
```

**Item Query**:
```json
{
  "id": 25000,
  "name": "Item-25000",
  "servedFrom": "cache",
  "responseTimeMs": 3
}
```

---

## TROUBLESHOOTING QUICK FIX

| Problem | Fix |
|---------|-----|
| **Port 8080 taken** | `--server.port=8081` |
| **Cache shows 0 items** | Wait for "cache loaded" in logs |
| **Swagger won't load** | Check app is running: `curl localhost:8080/api/cache/status` |
| **Refresh stuck** | Check logs, may need to wait or restart |
| **Swap returns 409** | Wait for secondary to reach 50,000 items |

---

## DEMO TIMELINE

```
-15 min: Start app (takes 30 sec to load 50K)
  0 min: DEMO STARTS
  0-5:  Verification
  5-13: Refresh mechanism
 13-23: Primary/Secondary swap
 23-30: Q&A
```

---

## WHAT TO EMPHASIZE

✅ **Zero downtime** during refresh (primary keeps serving)
✅ **Atomic swap** (old→secondary, secondary→primary)
✅ **Thread-safe** (concurrent requests safe)
✅ **Fast response** (3ms from cache vs 150ms DB)
✅ **Consistent data** (never partial reads)

---

## BEFORE YOU START

- [ ] App running and showing "cache loaded"
- [ ] Swagger UI loads at `http://localhost:8080/swagger-ui.html`
- [ ] Status shows `primaryCacheSize: 50000`
- [ ] Single item query returns in ~3ms
- [ ] You understand the difference between "primary" (active) and "secondary" (standby)

**READY TO DEMO!** ✅


