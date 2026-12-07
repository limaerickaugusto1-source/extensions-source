import io.github.keiyoushi.gradle.api.ContentWarning

plugins {
    alias(kei.plugins.extension)
}

keiyoushi {
    name = "ReBManga"
    versionCode = 1
    contentWarning = ContentWarning.SAFE
    libVersion = "1.6"

    source {
        name = "ReBManga"
        lang = "pt-BR"
        baseUrl = "https://www.rebmanga.com"
    }

    deeplink {
        path("/..*")
    }
}
