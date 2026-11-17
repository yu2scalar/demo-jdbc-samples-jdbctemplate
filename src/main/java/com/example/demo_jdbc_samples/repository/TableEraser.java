package com.example.demo_jdbc_samples.repository;

/**
 * Empties one table (POST /init?truncate=true and the load tests' init). The default is a DELETE in the caller's
 * transaction (NativeTableEraser); the "interlock" profile replaces it (Interlock refuses a DELETE without a WHERE
 * on the transaction path).
 */
public interface TableEraser {
    void erase(String table);
}
