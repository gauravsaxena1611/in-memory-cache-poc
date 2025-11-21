# 🚀 HOW TO RUN THE APPLICATION AND CREATE DATABASE FILES

## Step-by-Step Instructions

### Step 1: Open Command Prompt (NOT PowerShell)
- Press `Windows Key + R`
- Type `cmd` and press Enter
- This opens Command Prompt (NOT PowerShell)

### Step 2: Navigate to Project Directory
```cmd
cd D:\# OFFICE\CITI\## KTs & POCs\in-memory-cache-poc
```

**Verify you see**:
```
D:\# OFFICE\CITI\## KTs & POCs\in-memory-cache-poc>
```

### Step 3: Delete Old Database Files (Optional but Recommended)
```cmd
del cachepoc-db.mv.db 2>nul
del cachepoc-db.trace.db 2>nul
echo Database files deleted
```

### Step 4: Build the Application
```cmd
mvn clean package -DskipTests
```

**Expected Output** (last few lines):
```
[INFO] Building jar: D:\# OFFICE\CITI\## KTs & POCs\in-memory-cache-poc\target\cachepoc-0.0.1-SNAPSHOT.jar
[INFO] BUILD SUCCESS
```

**Wait**: This takes 2-3 minutes

### Step 5: Start the Application
```cmd
java -Xms1g -Xmx2g -jar target\cachepoc-0.0.1-SNAPSHOT.jar
```

**Expected Output** (watch these messages appear):
```
2025-11-20 XX:XX:XX [main] INFO c.e.cachepoc.CachePocApplication - Started CachePocApplication in 3.XXX seconds
2025-11-20 XX:XX:XX [main] INFO c.e.c.db.DbInitializer - Database is empty. Starting population with 50000 records
2025-11-20 XX:XX:XX [main] INFO c.e.c.db.DbInitializer - Population progress: 10000 / 50000 records created
2025-11-20 XX:XX:XX [main] INFO c.e.c.db.DbInitializer - Population progress: 20000 / 50000 records created
2025-11-20 XX:XX:XX [main] INFO c.e.c.db.DbInitializer - Population progress: 30000 / 50000 records created
2025-11-20 XX:XX:XX [main] INFO c.e.c.db.DbInitializer - Population progress: 40000 / 50000 records created
2025-11-20 XX:XX:XX [main] INFO c.e.c.db.DbInitializer - Population progress: 50000 / 50000 records created
[main] INFO ... Populating primary cache from database...
[main] INFO ... Primary cache loaded with 50000 items
```

**Wait**: This takes ~30 seconds total

**When you see "Primary cache loaded", the application is ready!**

### Step 6: Check for Database Files (In Another Command Prompt)

**IMPORTANT**: Keep the application running in the first window!

**Open a NEW Command Prompt window**:
- Press `Windows Key + R`
- Type `cmd` and press Enter

**Navigate and list files**:
```cmd
cd D:\# OFFICE\CITI\## KTs & POCs\in-memory-cache-poc
dir cachepoc-db*
```

**You should see**:
```
cachepoc-db.mv.db      (15-20 MB)
cachepoc-db.trace.db   (small file)
```

✅ **If you see these files, your database is working!**

### Step 7: Test the Application

**In a web browser, open**:
```
http://localhost:8080/swagger-ui.html
```

**You should see**:
- Swagger UI interface
- "In-Memory Cache POC API" title
- 5 API endpoints listed

✅ **If Swagger loads, your application is running!**

### Step 8: Keep Application Running

**Keep the first Command Prompt window open** with the application running. This is needed for:
- Your demo
- Database persistence
- API requests

---

## 📍 Database Files Location

**After running the application, you'll see these files in**:
```
D:\# OFFICE\CITI\## KTs & POCs\in-memory-cache-poc\
├── cachepoc-db.mv.db         ← Main database file
├── cachepoc-db.trace.db      ← Trace log
├── pom.xml
├── src/
├── target/
└── ...
```

---

## 🎯 Why Command Prompt (Not PowerShell)?

- PowerShell sometimes has issues with Java PATH
- Command Prompt is more reliable for running Java
- Simpler and more straightforward

---

## ✅ When Everything is Ready

You'll see:
1. ✅ Application logs showing "Primary cache loaded"
2. ✅ Two database files created: `cachepoc-db.mv.db` and `cachepoc-db.trace.db`
3. ✅ Swagger UI loads at http://localhost:8080/swagger-ui.html
4. ✅ Application continues running in Command Prompt

---

## 🚨 If Something Goes Wrong

### Java not found
**Solution**: 
- Close all windows
- Make sure Java 17+ is installed
- Use `java -version` in Command Prompt to verify
- Then retry from Step 1

### Build fails
**Solution**:
- Make sure you have internet connection (downloading dependencies)
- Try: `mvn clean`
- Then: `mvn clean package -DskipTests`

### Application crashes
**Solution**:
- Check the error message in Command Prompt
- Make sure port 8080 is not in use
- Restart the application

### Database files don't appear
**Solution**:
- Application might still be loading
- Wait 30+ seconds
- Watch for "Primary cache loaded" message
- Then check for files again

---

## 🎉 Success!

Once you see:
- ✅ Database files created
- ✅ Application running
- ✅ Swagger UI accessible

**You're ready for your demo!** 

Follow `DEMO_SCRIPT.md` for the actual demonstration.


