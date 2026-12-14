package id.rflihmmm.sakura

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
