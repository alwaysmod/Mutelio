package com.alwaysmod.mutelio.core

/** An update on its way down. [percent] is null when the size is not known. */
data class Download(val percent: Int?) {
    companion object {
        fun of(done: Long, total: Long) =
            Download(if (total > 0) (done * 100 / total).coerceIn(0L, 100L).toInt() else null)
    }
}
