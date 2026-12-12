package com.aether.launcher.system;

/** Power mode's shell, run by Shizuku with the phone's shell permissions. */
interface IAetherShell {
    /** Shizuku calls this to stop the service; the code is fixed by Shizuku. */
    void destroy() = 16777114;

    /** Runs one shell command; returns the exit code, a new line, then its output. */
    String run(String command) = 1;
}
