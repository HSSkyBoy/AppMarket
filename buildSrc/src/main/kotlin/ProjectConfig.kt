object ProjectConfig {
    const val APP_NAME = "AppMarket"
    const val PACKAGE_NAME = "top.app.market"
    const val APPLICATION_ID = "top.nkbe.appmarket"
    /** Emitted JVM bytecode and API compatibility target (decoupled from the host build JDK). */
    const val JVM_TARGET = 21

    object Android {
        const val MIN_SDK = 28
        const val TARGET_SDK = 37
        const val COMPILE_SDK = 37
        const val COMPILE_SDK_MINOR = 2
    }
}
