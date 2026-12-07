/*
 * Copyright 2016-2024 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 */

@file:Suppress("UnstableApiUsage")

import org.gradle.api.*
import org.gradle.api.artifacts.dsl.*
import org.gradle.api.provider.*
import org.gradle.api.publish.maven.*
import org.gradle.plugins.signing.*
import java.net.*

// Pom configuration

infix fun <T : Any> Property<T>.by(value: T) {
    set(value)
}

fun MavenPom.configureMavenCentralMetadata(project: Project) {
    name by project.name
    description by "Kotlin external declarations for browser APIs, generated from Web IDL, for Kotlin/JS and Kotlin/Wasm"
    url by "https://github.com/Kotlin/kotlinx-browser"

    licenses {
        license {
            name by "The Apache Software License, Version 2.0"
            url by "https://www.apache.org/licenses/LICENSE-2.0.txt"
            distribution by "repo"
        }
        // The KDoc adapted from MDN Web Docs (in the sources jars); see NOTICE.
        license {
            name by "Creative Commons Attribution-ShareAlike 2.5 Generic"
            url by "https://creativecommons.org/licenses/by-sa/2.5/"
            distribution by "repo"
            comments by "Documentation comments adapted from MDN Web Docs by Mozilla Contributors; see NOTICE"
        }
    }

    developers {
        developer {
            id by "JetBrains"
            name by "JetBrains Team"
            organization by "JetBrains"
            organizationUrl by "https://www.jetbrains.com"
        }
    }

    scm {
        url by "https://github.com/Kotlin/kotlinx-browser"
    }
}

fun configureMavenPublication(rh: RepositoryHandler, project: Project) {
    val repositoryUrl = project.getSensitiveProperty("libs.repo.url")
    if (!repositoryUrl.isNullOrBlank()) {
        rh.maven {
            url = URI(repositoryUrl)
            credentials {
                username = project.getSensitiveProperty("libs.repo.user")
                password = project.getSensitiveProperty("libs.repo.password")
            }
        }
    }
}

fun signPublicationIfKeyPresent(project: Project, publication: MavenPublication) {
    val keyId = project.getSensitiveProperty("libs.sign.key.id")
    val signingKey = project.getSensitiveProperty("libs.sign.key.private")
    val signingKeyPassphrase = project.getSensitiveProperty("libs.sign.passphrase")
    if (!signingKey.isNullOrBlank()) {
        project.extensions.configure<SigningExtension>("signing") {
            useInMemoryPgpKeys(keyId, signingKey, signingKeyPassphrase)
            sign(publication)
        }
    }
}

private fun Project.getSensitiveProperty(name: String): String? {
    return project.findProperty(name) as? String ?: System.getenv(name)
}
