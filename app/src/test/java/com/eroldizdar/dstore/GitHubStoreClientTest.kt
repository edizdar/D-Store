package com.eroldizdar.dstore

import com.eroldizdar.dstore.data.ApkAsset
import com.eroldizdar.dstore.data.GitHubStoreClient
import com.eroldizdar.dstore.data.RepoCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubStoreClientTest {

    @Test
    fun parseReposJson_skipsForksAndArchived() {
        val json = """
            [
              {"name":"Dizdar-Launcher","description":"TV Launcher","fork":false,"archived":false,"html_url":"https://github.com/edizdar/Dizdar-Launcher"},
              {"name":"forked-repo","description":"Skip","fork":true,"archived":false,"html_url":"https://github.com/edizdar/forked-repo"},
              {"name":"old-repo","description":"Skip","fork":false,"archived":true,"html_url":"https://github.com/edizdar/old-repo"},
              {"name":"Media_Viewer","description":null,"fork":false,"archived":false,"html_url":"https://github.com/edizdar/Media_Viewer"}
            ]
        """.trimIndent()

        val result = GitHubStoreClient.parseReposJson(json)
        assertEquals(2, result.size)
        assertEquals("Dizdar Launcher", result[0].displayName)
        assertEquals("Media Viewer", result[1].displayName)
        assertEquals("", result[1].description)
    }

    @Test
    fun parseReleaseJson_prefersNonDebugApkAndIgnoresNonApkOrHttp() {
        val candidate = RepoCandidate("DemoApp", "DemoApp", "Demo", "https://github.com/edizdar/DemoApp")
        val json = """
            {
              "tag_name": "v1.2.3",
              "published_at": "2026-12-20T10:15:00Z",
              "body": "Bug fixes",
              "html_url": "https://github.com/edizdar/DemoApp/releases/tag/v1.2.3",
              "assets": [
                {"name":"readme.txt","browser_download_url":"https://github.com/a/readme.txt","size":100},
                {"name":"DemoApp-debug.apk","browser_download_url":"https://github.com/a/DemoApp-debug.apk","size":1000},
                {"name":"DemoApp-release.apk","browser_download_url":"https://github.com/a/DemoApp-release.apk","size":2048},
                {"name":"insecure.apk","browser_download_url":"http://example.com/insecure.apk","size":500}
              ]
            }
        """.trimIndent()

        val app = GitHubStoreClient.parseReleaseJson(json, candidate)
        assertNotNull(app)
        assertEquals(2, app!!.apkAssets.size)
        assertEquals("DemoApp-release.apk", app.primaryApk.name)
        assertEquals("v1.2.3", app.versionTag)
        assertEquals("Bug fixes", app.releaseNotes)
    }

    @Test
    fun parseReleaseJson_returnsNullWhenNoApk() {
        val candidate = RepoCandidate("NoApk", "NoApk", "", "https://github.com/edizdar/NoApk")
        val json = """{"tag_name":"v1.0.0","assets":[{"name":"source.zip","browser_download_url":"https://github.com/a/source.zip","size":100}]}"""
        assertNull(GitHubStoreClient.parseReleaseJson(json, candidate))
    }

    @Test
    fun selectPrimaryApk_fallsBackToDebugWhenOnlyDebugExists() {
        val assets = listOf(ApkAsset("app-debug.apk", "https://example.com/app-debug.apk", 1234))
        assertEquals("app-debug.apk", GitHubStoreClient.selectPrimaryApk(assets)?.name)
    }

    @Test
    fun extractSemver_and_compareVersions() {
        assertEquals("2.5.1", GitHubStoreClient.extractSemver("v2.5.1-beta"))
        assertEquals("1.0", GitHubStoreClient.extractSemver("Release 1.0"))
        assertEquals("", GitHubStoreClient.extractSemver("latest"))

        assertTrue(GitHubStoreClient.compareVersions("1.0.1", "1.0.0") > 0)
        assertTrue(GitHubStoreClient.compareVersions("1.10.0", "1.2.9") > 0)
        assertEquals(0, GitHubStoreClient.compareVersions("1.2", "1.2.0"))
        assertTrue(GitHubStoreClient.compareVersions("1.0.0", "2.0.0") < 0)
    }

    @Test
    fun formatBytes_and_formatIsoDate() {
        assertEquals("0 B", GitHubStoreClient.formatBytes(0))
        assertEquals("512 B", GitHubStoreClient.formatBytes(512))
        assertEquals("2 KB", GitHubStoreClient.formatBytes(2048))
        assertEquals("1.5 MB", GitHubStoreClient.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("20.12.2026", GitHubStoreClient.formatIsoDate("2026-12-20T10:15:00Z"))
        assertEquals("", GitHubStoreClient.formatIsoDate("bad"))
    }

    @Test
    fun localizeBilingualDescription_splitsByLanguage() {
        val slash = "Windows ve Android için hızlı Fotoğraf Görüntüleyici / Fast Photo Viewer for Windows and Android"
        assertEquals("Windows ve Android için hızlı Fotoğraf Görüntüleyici", GitHubStoreClient.localizeBilingualDescription(slash, false))
        assertEquals("Fast Photo Viewer for Windows and Android", GitHubStoreClient.localizeBilingualDescription(slash, true))

        val pipe = "Sosyal medyada sahte hesap tespit aracı | Cross-platform impersonation detector"
        assertEquals("Sosyal medyada sahte hesap tespit aracı", GitHubStoreClient.localizeBilingualDescription(pipe, false))
        assertEquals("Cross-platform impersonation detector", GitHubStoreClient.localizeBilingualDescription(pipe, true))
    }

    @Test
    fun localizeReleaseNotes_extractsMatchingSection() {
        val notes = """
            ## Türkçe (TR)
            Yeni özellikler eklendi.
            ## English (EN)
            New features added.
        """.trimIndent()
        assertEquals("Yeni özellikler eklendi.", GitHubStoreClient.localizeReleaseNotes(notes, false))
        assertEquals("New features added.", GitHubStoreClient.localizeReleaseNotes(notes, true))
    }

    @Test
    fun parseCatalogJson_and_buildUpdateInfoFromCatalog() {
        val json = """
            {
              "schemaVersion": 1,
              "owner": "edizdar",
              "apps": [
                {
                  "repoName": "D-Store",
                  "displayName": "D Store",
                  "description": "APK Store",
                  "versionTag": "v1.2.0",
                  "publishedAt": "2026-12-27T00:00:00Z",
                  "releaseNotes": "Updates",
                  "htmlUrl": "https://github.com/edizdar/D-Store/releases/tag/v1.2.0",
                  "defaultBranch": "main",
                  "apkAssets": [{"name":"DStore-v1.2.0.apk","url":"https://github.com/edizdar/D-Store/releases/download/v1.2.0/DStore-v1.2.0.apk","size":123456}],
                  "primaryApk": {"name":"DStore-v1.2.0.apk","url":"https://github.com/edizdar/D-Store/releases/download/v1.2.0/DStore-v1.2.0.apk","size":123456}
                }
              ]
            }
        """.trimIndent()
        val apps = GitHubStoreClient.parseCatalogJson(json)
        assertEquals(1, apps.size)
        assertEquals("D-Store", apps[0].repoName)
        val update = GitHubStoreClient.buildUpdateInfoFromCatalog(apps, "1.0.6")
        assertNotNull(update)
        assertTrue(update!!.isUpdateAvailable)
        assertEquals("1.2.0", update.versionName)
    }
}
