package com.example.pagekeeper.core.fb2

data class Fb2Metadata(
    val title: String?,
    val author: String?,
    val coverBytes: ByteArray?,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Fb2Metadata) return false
        return title == other.title &&
            author == other.author &&
            coverBytes.contentEquals(other.coverBytes)
    }

    override fun hashCode(): Int {
        var result = title?.hashCode() ?: 0
        result = 31 * result + (author?.hashCode() ?: 0)
        result = 31 * result + (coverBytes?.contentHashCode() ?: 0)
        return result
    }
}
