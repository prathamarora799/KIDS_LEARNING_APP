package com.pratham.final_prj;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class AppExecutors {
    private static final Executor disk = Executors.newSingleThreadExecutor();
    public static Executor diskIO() { return disk; }
}
