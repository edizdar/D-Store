package com.eroldizdar.dstore

import com.eroldizdar.dstore.data.ApkAsset
import com.eroldizdar.dstore.data.GitHubStoreClient
import com.eroldizdar.dstore.data.RepoCandidate
import com.eroldizdar.dstore.data.StoreApp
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

    @Test
    fun selectPrimaryApk_prefersHighestVersionAndNonDebug() {
        val keepNotesAssets = listOf(
            ApkAsset("KeepNotes-v2.0.apk", "https://example.com/KeepNotes-v2.0.apk", 10055325),
            ApkAsset("KeepNotes-v2.2.apk", "https://example.com/KeepNotes-v2.2.apk", 8786318)
        )
        assertEquals("KeepNotes-v2.2.apk", GitHubStoreClient.selectPrimaryApk(keepNotesAssets)?.name)

        val sismoAssets = listOf(
            ApkAsset("sismoradar.apk", "https://example.com/sismoradar.apk", 4079885),
            ApkAsset("sismoradar_V1.5.apk", "https://example.com/sismoradar_V1.5.apk", 4610827),
            ApkAsset("sismoradar_V2.0.apk", "https://example.com/sismoradar_V2.0.apk", 4734882)
        )
        assertEquals("sismoradar_V2.0.apk", GitHubStoreClient.selectPrimaryApk(sismoAssets)?.name)

        val mediaViewerAssets = listOf(
            ApkAsset("MediaViewer.apk", "https://example.com/MediaViewer.apk", 25000000),
            ApkAsset("MediaViewer_v1.6.3.apk", "https://example.com/MediaViewer_v1.6.3.apk", 25000000),
            ApkAsset("MediaViewer_v9.9.9-debug.apk", "https://example.com/debug.apk", 30000000)
        )
        assertEquals("MediaViewer_v1.6.3.apk", GitHubStoreClient.selectPrimaryApk(mediaViewerAssets)?.name)
    }

    @Test
    fun parseReleaseEventsJson_extractsLatestApkAndSkipsDraftOrNonApk() {
        val eventsJson = """
            [
              {
                "type": "PushEvent",
                "repo": {"name": "edizdar/IgnoreMe"},
                "payload": {}
              },
              {
                "type": "ReleaseEvent",
                "repo": {"name": "edizdar/OtherDesktop"},
                "payload": {
                  "release": {
                    "draft": false,
                    "tag_name": "v1.0.0",
                    "published_at": "2026-12-28T18:00:00Z",
                    "assets": [
                      {"name": "app.exe", "browser_download_url": "https://github.com/edizdar/OtherDesktop/releases/download/v1.0.0/app.exe", "size": 500}
                    ]
                  }
                }
              },
              {
                "type": "ReleaseEvent",
                "repo": {"name": "edizdar/DraftApp"},
                "payload": {
                  "release": {
                    "draft": true,
                    "tag_name": "v1.0.0",
                    "published_at": "2026-12-28T19:00:00Z",
                    "assets": [
                      {"name": "DraftApp.apk", "browser_download_url": "https://github.com/edizdar/DraftApp/releases/download/v1.0.0/DraftApp.apk", "size": 500}
                    ]
                  }
                }
              },
              {
                "type": "ReleaseEvent",
                "repo": {"name": "edizdar/NewApp"},
                "payload": {
                  "release": {
                    "draft": false,
                    "tag_name": "v1.0.1",
                    "published_at": "2026-12-28T17:00:00Z",
                    "body": "Initial",
                    "html_url": "https://github.com/edizdar/NewApp/releases/tag/v1.0.1",
                    "assets": [
                      {"name": "NewApp-v1.0.1.apk", "browser_download_url": "https://github.com/edizdar/NewApp/releases/download/v1.0.1/NewApp-v1.0.1.apk", "size": 1000}
                    ]
                  }
                }
              },
              {
                "type": "ReleaseEvent",
                "repo": {"name": "edizdar/NewApp"},
                "payload": {
                  "release": {
                    "draft": false,
                    "tag_name": "v1.0.2",
                    "published_at": "2026-12-28T18:30:00Z",
                    "body": "Latest",
                    "html_url": "https://github.com/edizdar/NewApp/releases/tag/v1.0.2",
                    "assets": [
                      {"name": "NewApp-v1.0.2.apk", "browser_download_url": "https://github.com/edizdar/NewApp/releases/download/v1.0.2/NewApp-v1.0.2.apk", "size": 2000}
                    ]
                  }
                }
              }
            ]
        """.trimIndent()

        val parsed = GitHubStoreClient.parseReleaseEventsJson(eventsJson, "edizdar")
        assertEquals(1, parsed.size)
        assertEquals("NewApp", parsed[0].repoName)
        assertEquals("v1.0.2", parsed[0].versionTag)
        assertEquals("NewApp-v1.0.2.apk", parsed[0].primaryApk.name)
    }

    @Test
    fun mergeCatalogWithEvents_addsNewUpgradesNewerAndIgnoresOlder() {
        val oldApk = ApkAsset("App-v1.0.0.apk", "https://example.com/1.apk", 100)
        val newApk = ApkAsset("App-v2.0.0.apk", "https://example.com/2.apk", 200)
        val catalogApps = listOf(
            StoreApp(
                repoName = "ExistingNewer",
                displayName = "ExistingNewer",
                description = "Catalog desc",
                versionTag = "v2.0.0",
                publishedAt = "2026-12-28T18:00:00Z",
                releaseNotes = "",
                htmlUrl = "https://github.com/edizdar/ExistingNewer",
                apkAssets = listOf(newApk),
                primaryApk = newApk,
                defaultBranch = "master"
            ),
            StoreApp(
                repoName = "ExistingOlder",
                displayName = "ExistingOlder",
                description = "Keep this desc",
                versionTag = "v1.0.0",
                publishedAt = "2026-12-27T12:00:00Z",
                releaseNotes = "",
                htmlUrl = "https://github.com/edizdar/ExistingOlder",
                apkAssets = listOf(oldApk),
                primaryApk = oldApk,
                defaultBranch = "develop"
            )
        )
        val eventApps = listOf(
            StoreApp(
                repoName = "ExistingNewer",
                displayName = "ExistingNewer",
                description = "",
                versionTag = "v1.0.0",
                publishedAt = "2026-12-27T01:00:00Z",
                releaseNotes = "",
                htmlUrl = "https://github.com/edizdar/ExistingNewer",
                apkAssets = listOf(oldApk),
                primaryApk = oldApk,
                defaultBranch = "main"
            ),
            StoreApp(
                repoName = "ExistingOlder",
                displayName = "ExistingOlder",
                description = "",
                versionTag = "v2.0.0",
                publishedAt = "2026-12-28T19:00:00Z",
                releaseNotes = "Updated",
                htmlUrl = "https://github.com/edizdar/ExistingOlder",
                apkAssets = listOf(newApk),
                primaryApk = newApk,
                defaultBranch = "main"
            ),
            StoreApp(
                repoName = "BrandNew",
                displayName = "BrandNew",
                description = "Fresh",
                versionTag = "v1.0.0",
                publishedAt = "2026-12-28T20:00:00Z",
                releaseNotes = "",
                htmlUrl = "https://github.com/edizdar/BrandNew",
                apkAssets = listOf(oldApk),
                primaryApk = oldApk,
                defaultBranch = "main"
            )
        )

        val merged = GitHubStoreClient.mergeCatalogWithEvents(catalogApps, eventApps)
        assertEquals(3, merged.size)
        assertEquals("BrandNew", merged[0].repoName)
        assertEquals("ExistingOlder", merged[1].repoName)
        assertEquals("v2.0.0", merged[1].versionTag)
        assertEquals("Keep this desc", merged[1].description)
        assertEquals("develop", merged[1].defaultBranch)
        assertEquals("ExistingNewer", merged[2].repoName)
        assertEquals("v2.0.0", merged[2].versionTag)
    }
}
