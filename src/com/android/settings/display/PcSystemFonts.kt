/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.display

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.fonts.FontFamilyUpdateRequest
import android.graphics.fonts.FontFileUpdateRequest
import android.graphics.fonts.FontFileUtil
import android.graphics.fonts.FontManager
import android.graphics.fonts.FontStyle
import android.graphics.fonts.FontVariationAxis
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.Settings
import android.text.FontConfig
import android.util.Log
import com.android.settings.R
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

/**
 * The font of the system UI and the apps (Settings > Display > Font), through FontManager: the
 * chosen family replaces the named families "sans-serif" (the apps' default), "google-sans*" and
 * "variable-*" (SystemUI's text, LineageOS' Google Sans Flex). New processes read it when they
 * start; SystemUI restarts itself when [SETTING] changes and the home app is restarted here.
 *
 * Our FontManagerService (frameworks/base) takes font files without a signature from the system
 * uid, lets a named family point at a preinstalled font, and drops a family's update for
 * [RESET_POSTSCRIPT_NAME]. A font file not in the system's font map is copied to /data/fonts by
 * FontManager, sealed with fs-verity when /data has it (a userdata folder on ext4 does not).
 */
object PcSystemFonts {

    /** Settings.Global: "<choice key>:<font config version>"; SystemUI restarts on a change. */
    const val SETTING = "pc_system_font"

    /** Settings.Global: the PostScript names of the fonts the person added, one per line. */
    private const val ADDED = "pc_added_fonts"

    const val DEFAULT = "default"

    private const val ADDED_PREFIX = "added:"
    private const val TAG = "PcSystemFonts"

    // Must match UpdatableFontDir.RESET_POSTSCRIPT_NAME.
    private const val RESET_POSTSCRIPT_NAME = "pc.reset-named-family"

    private const val SANS_SERIF = "sans-serif"
    private val SYSTEM_UI_FAMILY_PREFIXES = listOf("google-sans", "variable-")

    private const val MAX_FONT_BYTES = 32L * 1024 * 1024
    private val WEIGHTS = (100..900 step 100).toList()
    private const val SLANTED_DEGREES = -10f

    private val WGHT = tag("wght")
    private val ITAL = tag("ital")
    private val SLNT = tag("slnt")

    /** Font file MIME types the file picker offers; files often come as octet-stream. */
    val MIME_TYPES =
        arrayOf(
            "font/ttf",
            "font/otf",
            "font/sfnt",
            "application/x-font-ttf",
            "application/x-font-otf",
            "application/font-sfnt",
            "application/vnd.ms-opentype",
            "application/octet-stream",
        )

    data class Choice(val key: String, val label: CharSequence, val files: List<File>)

    private class Bundled(val key: String, val label: String, val paths: List<String>)

    private val BUNDLED =
        listOf(
            Bundled("roboto", "Roboto", listOf("/system/fonts/Roboto-Regular.ttf")),
            Bundled(
                "google_sans_flex",
                "Google Sans Flex",
                listOf("/product/fonts/GoogleSansFlex-Regular.ttf"),
            ),
            Bundled("roboto_flex", "Roboto Flex", listOf("/system/fonts/RobotoFlex-Regular.ttf")),
            Bundled(
                "source_sans_pro",
                "Source Sans Pro",
                styles("/system/fonts/SourceSansPro", "SemiBold"),
            ),
            Bundled("noto_serif", "Noto Serif", styles("/system/fonts/NotoSerif", null)),
            Bundled("lato", "Lato", styles("/product/fonts/Lato", "Medium")),
            Bundled("rubik", "Rubik", styles("/product/fonts/Rubik", "Medium")),
            Bundled(
                "comfortaa",
                "Comfortaa",
                listOf("/product/fonts/Comfortaa-VariableFont_wght.ttf"),
            ),
        )

    /** The static files of a family: regular, italic, an optional middle weight, bold. */
    private fun styles(prefix: String, middleWeight: String?): List<String> =
        listOfNotNull(
                "Regular",
                "Italic",
                middleWeight,
                middleWeight?.let { "${it}Italic" },
                "Bold",
                "BoldItalic",
            )
            .map { "$prefix-$it.ttf" }

    fun fontManager(context: Context): FontManager? =
        context.getSystemService(FontManager::class.java)

    /** Default first, then the bundled families present in this build, then the added fonts. */
    fun choices(context: Context): List<Choice> {
        val bundled =
            BUNDLED.map { Choice(it.key, it.label, it.paths.map(::File)) }
                .filter { choice -> choice.files.all(File::exists) }
        val default = Choice(DEFAULT, context.getString(R.string.pc_font_default), emptyList())
        return listOf(default) + bundled + addedChoices(context)
    }

    fun currentKey(context: Context): String =
        Settings.Global.getString(context.contentResolver, SETTING)
            ?.substringBeforeLast(':')
            ?.takeIf { it.isNotEmpty() } ?: DEFAULT

    fun currentLabel(context: Context): CharSequence {
        val key = currentKey(context)
        return choices(context).firstOrNull { it.key == key }?.label
            ?: context.getString(R.string.pc_font_default)
    }

    private fun addedNames(context: Context): List<String> =
        Settings.Global.getString(context.contentResolver, ADDED)
            ?.lines()
            ?.filter(String::isNotBlank)
            .orEmpty()

    private fun addedChoices(context: Context): List<Choice> {
        val names = addedNames(context)
        if (names.isEmpty()) return emptyList()
        val config = fontManager(context)?.fontConfig ?: return emptyList()
        val files = updatableFiles(config)
        return names.mapNotNull { name ->
            files[name]?.let { Choice(ADDED_PREFIX + name, labelOf(name), listOf(it)) }
        }
    }

    private fun labelOf(postScriptName: String): String =
        postScriptName.removeSuffix("-Regular").replace('-', ' ')

    /** The fonts FontManager installed on /data, by PostScript name. */
    private fun updatableFiles(config: FontConfig): Map<String, File> =
        allFonts(config)
            .filter { it.file.path.startsWith("/data/") }
            .associate { it.postScriptName to it.file }

    private fun allFonts(config: FontConfig): Sequence<FontConfig.Font> =
        (config.namedFamilyLists.asSequence().flatMap { it.families.asSequence() } +
                config.fontFamilies.asSequence())
            .flatMap { it.fontList.asSequence() }

    /** Applies [choice] to every target family. Returns a FontManager result code. */
    fun apply(context: Context, choice: Choice): Int {
        val fontManager =
            fontManager(context) ?: return FontManager.RESULT_ERROR_FONT_UPDATER_DISABLED
        val config = fontManager.fontConfig
        val result =
            if (choice.key == DEFAULT) reset(fontManager, config)
            else replace(fontManager, config, choice.files)
        if (result == FontManager.RESULT_SUCCESS) onApplied(context, fontManager, choice.key)
        return result
    }

    /** Copies the picked file, applies it and remembers it in [ADDED]. */
    fun add(context: Context, uri: Uri): Int {
        val copy = File(context.cacheDir, "pc-added-font")
        try {
            if (!copyFont(context, uri, copy)) return FontManager.RESULT_ERROR_INVALID_FONT_FILE
            val face = readFace(copy) ?: return FontManager.RESULT_ERROR_INVALID_FONT_FILE
            val name = face.postScriptName
            val result = apply(context, Choice(ADDED_PREFIX + name, labelOf(name), listOf(copy)))
            if (result == FontManager.RESULT_SUCCESS) remember(context, face.postScriptName)
            return result
        } finally {
            copy.delete()
        }
    }

    private fun copyFont(context: Context, uri: Uri, target: File): Boolean =
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return false
            input.use { source ->
                target.outputStream().use { sink ->
                    val copied = source.copyTo(sink)
                    copied in 1..MAX_FONT_BYTES
                }
            }
        } catch (e: IOException) {
            Log.w(TAG, "Could not read $uri", e)
            false
        } catch (e: SecurityException) {
            Log.w(TAG, "Could not read $uri", e)
            false
        }

    private fun remember(context: Context, postScriptName: String) {
        val names = (addedNames(context) + postScriptName).distinct()
        Settings.Global.putString(context.contentResolver, ADDED, names.joinToString("\n"))
    }

    private fun onApplied(context: Context, fontManager: FontManager, key: String) {
        val version = fontManager.fontConfig.configVersion
        Settings.Global.putString(context.contentResolver, SETTING, "$key:$version")
        restartHome(context)
    }

    /** The home app reads the font map once, when it starts; the system starts it again. */
    private fun restartHome(context: Context) {
        val home =
            context.packageManager
                .resolveActivity(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
                    PackageManager.MATCH_DEFAULT_ONLY,
                )
                ?.activityInfo
                ?.packageName ?: return
        if (home == context.packageName || home == "android") return
        context.getSystemService(ActivityManager::class.java)?.forceStopPackage(home)
    }

    /** The named families the choice replaces: the apps' default and SystemUI's. */
    private fun targets(config: FontConfig): List<String> =
        (listOf(SANS_SERIF) + config.namedFamilyLists.map { it.name })
            .filter { name ->
                name == SANS_SERIF || SYSTEM_UI_FAMILY_PREFIXES.any(name::startsWith)
            }
            .distinct()

    private fun reset(fontManager: FontManager, config: FontConfig): Int {
        val reset =
            listOf(FontFamilyUpdateRequest.Font.Builder(RESET_POSTSCRIPT_NAME, FontStyle()).build())
        val request = FontFamilyUpdateRequest.Builder()
        targets(config).forEach {
            request.addFontFamily(FontFamilyUpdateRequest.FontFamily.Builder(it, reset).build())
        }
        return fontManager.updateFontFamily(request.build(), config.configVersion)
    }

    private fun replace(fontManager: FontManager, config: FontConfig, files: List<File>): Int {
        val faces = files.map { readFace(it) ?: return FontManager.RESULT_ERROR_INVALID_FONT_FILE }
        val known = allFonts(config).map { it.postScriptName }.toSet()
        val opened = mutableListOf<ParcelFileDescriptor>()
        try {
            val request = FontFamilyUpdateRequest.Builder()
            files.zip(faces)
                .filter { (_, face) -> face.postScriptName !in known }
                .forEach { (file, _) ->
                    val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    opened += fd
                    // No signature: our FontManagerService accepts that from the system uid.
                    request.addFontFileUpdateRequest(FontFileUpdateRequest(fd, ByteArray(0)))
                }
            val fonts = faces.flatMap(Face::entries)
            targets(config).forEach {
                request.addFontFamily(FontFamilyUpdateRequest.FontFamily.Builder(it, fonts).build())
            }
            return fontManager.updateFontFamily(request.build(), config.configVersion)
        } catch (e: IOException) {
            Log.w(TAG, "Could not open a font file", e)
            return FontManager.RESULT_ERROR_FAILED_TO_WRITE_FONT_FILE
        } finally {
            opened.forEach(ParcelFileDescriptor::close)
        }
    }

    /** What a font file says about itself: name, style and variable axes. */
    private class Face(
        val postScriptName: String,
        val weight: Int,
        val isItalic: Boolean,
        val axes: Set<Int>,
    ) {
        /**
         * A static font is one entry. A variable font with a weight axis gets every weight, and
         * italic ones when it has an italic or slant axis.
         */
        fun entries(): List<FontFamilyUpdateRequest.Font> {
            if (WGHT !in axes) return listOf(font(weight, isItalic, emptyList()))
            val upright = WEIGHTS.map { font(it, false, listOf(weightAxis(it))) }
            val italicAxis = italicAxis() ?: return upright
            return upright + WEIGHTS.map { font(it, true, listOf(weightAxis(it), italicAxis)) }
        }

        private fun weightAxis(weight: Int) = FontVariationAxis("wght", weight.toFloat())

        private fun italicAxis(): FontVariationAxis? =
            when {
                ITAL in axes -> FontVariationAxis("ital", 1f)
                SLNT in axes -> FontVariationAxis("slnt", SLANTED_DEGREES)
                else -> null
            }

        private fun font(weight: Int, italic: Boolean, axes: List<FontVariationAxis>) =
            FontFamilyUpdateRequest.Font.Builder(
                    postScriptName,
                    FontStyle(weight, slantOf(italic)),
                )
                .setAxes(axes)
                .build()

        private fun slantOf(italic: Boolean): Int =
            if (italic) FontStyle.FONT_SLANT_ITALIC else FontStyle.FONT_SLANT_UPRIGHT
    }

    private fun readFace(file: File): Face? =
        try {
            RandomAccessFile(file, "r").use { raf ->
                val buffer: ByteBuffer =
                    raf.channel.map(FileChannel.MapMode.READ_ONLY, 0, raf.length())
                val name = FontFileUtil.getPostScriptName(buffer, 0) ?: return null
                val style = FontFileUtil.analyzeStyle(buffer, 0, null)
                val isAnalyzed = FontFileUtil.isSuccess(style)
                val weight =
                    if (isAnalyzed) FontFileUtil.unpackWeight(style)
                    else FontStyle.FONT_WEIGHT_NORMAL
                Face(
                    postScriptName = name,
                    weight = weight,
                    isItalic = isAnalyzed && FontFileUtil.unpackItalic(style),
                    axes = FontFileUtil.getSupportedAxes(buffer, 0),
                )
            }
        } catch (e: IOException) {
            Log.w(TAG, "Not a font: $file", e)
            null
        } catch (e: RuntimeException) {
            Log.w(TAG, "Not a font: $file", e)
            null
        }

    private fun tag(name: String): Int = name.fold(0) { acc, c -> (acc shl 8) or c.code }
}
