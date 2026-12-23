package com.chahd.blocnotes.domain.model

enum class NoteCategory(val label: String) {
    PERSONAL("Personal"),
    WORK("Work"),
    STUDY("Study"),
    IDEAS("Ideas");

    companion object {
        fun fromLabel(label: String): NoteCategory =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: PERSONAL
    }
}

enum class NoteColor(val hex: Long) {
    DEFAULT(0xFFF4F2FF),
    PEACH(0xFFFFE8D6),
    MINT(0xFFDDF3E4),
    SKY(0xFFDDEBFF),
    ROSE(0xFFFFDEE2),
    LEMON(0xFFFFF9C4);

    companion object {
        val all = entries.toList()
    }
}

data class Note(
    val id: Long = 0,
    val title: String,
    val content: String,
    val category: NoteCategory = NoteCategory.PERSONAL,
    val color: NoteColor = NoteColor.DEFAULT,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isBlank: Boolean get() = title.isBlank() && content.isBlank()
}
