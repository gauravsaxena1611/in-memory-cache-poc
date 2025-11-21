# Spring Boot In-Memory Caching POC  
### Demonstrating Cache Refresh & Primary/Secondary (Active/Standby) Cache Switchover

---

## 📌 Overview

This document defines the *complete problem description* for a Proof of Concept (POC) that demonstrates advanced **in-memory caching behavior** using **Spring Boot** without any external infrastructure dependencies.

The focus of the POC is on:

1. **Configurable Cache Refreshing**  
2. **Primary–Secondary (Active/Standby) Cache Architecture**  
3. **Zero-Downtime Cache Switchover**  
4. **Simulated slow-loading data to demonstrate the value of caching**

This specification is based on the detailed requirements extracted from the discussion transcript.

---

## 🎯 Objective

Create a simple, self-contained Spring Boot POC that demonstrates:

- How in-memory caches can dramatically improve response times.
- How to rebuild caches safely in the background.
- How to atomically swap a new cache into production without users ever seeing partial or inconsistent data.
- How to configure cache refresh timing externally (e.g., via `application.properties`).

---

## 📦 Scope

### ✅ Included
- Spring Boot application
- In-memory (local JVM) caching only
- Configurable scheduled refresh
- Manual refresh trigger
- Primary (active) & secondary (standby) cache pattern
- Simulated long-running data load
- Demonstration of atomic cache swap
- Logging / endpoints to verify behavior
- No external systems required

### ❌ Excluded
- Kafka  
- Oracle DB  
- Redis / Hazelcast / Any distributed cache  
- Any external infrastructure

---

## 🔍 Detailed Requirements

### 1. **Simplicity**
The POC must **not** use:
- Kafka  
- Oracle DB  
- External messaging systems  
- External caching providers  

The goal is a purely **local**, **in-process**, **lightweight** application.

---

### 2. **Cache Refreshing**

The POC must demonstrate:

#### ⏱️ Configurable Scheduled Refresh
- Refresh frequency controlled via configuration.
- Examples:
  - Hourly
  - Daily
  - Twice a day
- Scheduling should be adjustable via `application.properties`.

#### 🔄 Manual Trigger Refresh
- API endpoint to force refresh.
- Refresh must occur **asynchronously**.

---

### 3. **Primary & Secondary Cache Architecture**

This is the **core concept**.

Two caches must always exist:

| Cache | Purpose |
|-------|----------|
| **Primary Cache** | Active cache. All read operations go here. |
| **Secondary Cache** | Standby cache. This is rebuilt in background. |

#### 🔁 Switchover Process
1. Secondary cache starts loading in background.
2. Loading may take a long time (e.g., 30 minutes).
3. Once fully loaded:
   - Validate the cache.
   - Perform an *atomic pointer swap*:
     - Secondary → becomes Primary
     - Primary → becomes Secondary
4. Users never see partially built data.

This pattern is similar to:
- Blue/Green deployment  
- Double buffering  
- Zero-downtime cache refresh  

---

## 📘 Why Secondary Cache Is Needed

From the discussion:

- Cache load can take long (e.g., 30 minutes).
- If you rebuild the primary cache directly:
  - Users may see partial, incomplete, or inconsistent data.
- The system must remain responsive.
- Rebuilding data must not affect users.

Therefore:

> 🟦 Build cache offline → 🟩 Validate → 🔁 Swap safely

---

## ⚙️ Configuration Requirements

All refresh and swap behavior must be externally configured:

- Refresh interval  
- Enable/disable scheduler  
- Logging settings  
- Data load size simulation  

No hardcoded values.

---

## 💡 Expected Behavior

### ✔ Reading from Cache
- Always reads from **primary cache**
- Must be fast (in-memory lookup)

### ✔ Background Cache Build
- Asynchronous
- Long load time simulated (e.g., sleep or large dataset generation)
- Does **not** interfere with reads

### ✔ Successful Cache Swap
- When secondary is fully loaded:
  - Validate
  - Swap atomically
- Old primary becomes standby

### ❌ Failed Load
- Do **not** swap
- Primary remains unchanged
- Log error appropriately

---

## ⚠️ Constraints & Assumptions

- Only **local JVM memory** may be used.
- Cache must be backed by standard Java collections (e.g., HashMap).
- Thread-safe behavior required during swap.
- No distributed synchronization.
- Cache swap must not cause race conditions.

---

## 📚 Functional Scenarios

### 1. **Normal Read**
User requests → served instantly from primary cache.

### 2. **Scheduled Refresh**
Scheduler triggers → background thread loads secondary cache.

### 3. **Manual Refresh**
Admin calls endpoint → background loader starts.

### 4. **Successful Validation + Swap**
Full secondary cache is ready → swap → new primary serves traffic.

### 5. **Secondary Load Failure**
Secondary fails to load → no swap happens → primary remains intact.

---

## 📈 Observability

The POC must produce logs showing:
- Cache refresh start
- Load progress (e.g., percentage, timers)
- Cache load completion
- Validation status
- Swap events
- Refresh errors

Expose status via:
- REST endpoint  
- Or logs only  

---

## 🧱 Architecture Diagram (ASCII)

