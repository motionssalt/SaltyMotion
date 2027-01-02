package com.motionsalt.saltystudio.export

/** The six export types. Each has one fixed public folder; there is no folder chooser. */
enum class ExportKind(val label: String, val folder: String, val extension: String, val mime: String) {
    VIDEO("Video", "Movies/Salty Studio", "mp4", "video/mp4"),
    AUDIO("Audio only", "Music/Salty Studio", "m4a", "audio/mp4"),
    FRAME("Current frame (PNG)", "Pictures/Salty Studio", "png", "image/png"),
    SEQUENCE("PNG sequence", "Pictures/Salty Studio", "png", "image/png"),
    GIF("GIF", "Pictures/Salty Studio", "gif", "image/gif"),
    PACKAGE("Project package", "Documents/Salty Studio", "zip", "application/zip"),
}

object ExportNames {
    fun safe(name: String) = name.replace(Regex("[^\\p{L}\\p{N} _-]"), "_").trim().ifBlank { "project" }.take(60)
    fun file(name: String, kind: ExportKind) = "${safe(name)}.${kind.extension}"

    /** PNG sequences get a folder of their own, named after the project and the start of the export. */
    fun sequenceFolder(name: String, stamp: Long) = "${ExportKind.SEQUENCE.folder}/${safe(name)} $stamp"
    fun sequenceFile(name: String, index: Int) = "%s_%05d.png".format(java.util.Locale.ROOT, safe(name), index)
}
