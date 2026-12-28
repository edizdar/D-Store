package com.eroldizdar.dstore

import com.eroldizdar.dstore.ui.AppStrings
import com.eroldizdar.dstore.ui.StoreStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StringsTest {

    private fun allValues(strings: StoreStrings): List<String> = listOf(
        strings.appTitle,
        strings.subtitle,
        strings.searchPlaceholder,
        strings.refresh,
        strings.about,
        strings.details,
        strings.downloadAndInstall,
        strings.chooseApk,
        strings.cancel,
        strings.close,
        strings.retry,
        strings.loadingCatalog,
        strings.emptyCatalog,
        strings.emptySearch,
        strings.cacheNoticePrefix,
        strings.downloading,
        strings.installStarted,
        strings.downloadFailed,
        strings.installFailed,
        strings.unknownSourcesTitle,
        strings.unknownSourcesBody,
        strings.openSettings,
        strings.releaseNotesTitle,
        strings.noReleaseNotes,
        strings.openOnGitHub,
        strings.apkFilesTitle,
        strings.chooseApkTitle,
        strings.updateBannerPrefix,
        strings.updateNow,
        strings.checkForUpdates,
        strings.checkingUpdates,
        strings.upToDate,
        strings.updateFound,
        strings.clearCache,
        strings.cacheCleared,
        strings.cacheSizeLabel,
        strings.developerLabel,
        strings.licenseLabel,
        strings.noDescription,
        strings.appCountSuffix,
        strings.downloadAlreadyRunning,
        strings.openLinkFailed,
        strings.apkVersionLabel,
        strings.releasedOnLabel,
        strings.dismiss,
        strings.rateLimitCatalogFallback,
        strings.searchDone
    )

    @Test
    fun bothLanguagesHaveNonBlankStrings() {
        val trValues = allValues(AppStrings.tr)
        val enValues = allValues(AppStrings.en)
        assertEquals(trValues.size, enValues.size)
        assertTrue(trValues.all { it.isNotBlank() })
        assertTrue(enValues.all { it.isNotBlank() })
    }

    @Test
    fun stringsContainNoForbiddenCodesOrFlagEmojis() {
        val combined = allValues(AppStrings.tr) + allValues(AppStrings.en)
        val forbiddenWord = Regex("""\b(GB|UK|US)\b""")
        for (value in combined) {
            assertFalse("Forbidden code found in: $value", forbiddenWord.containsMatchIn(value))
            assertFalse("Regional indicator found in: $value", value.codePoints().anyMatch { it in 0x1F1E6..0x1F1FF })
        }
    }
}
