package com.chessmaster.academy

/**
 * Contract for the future chess academy. Phase 1 ships no implementation.
 *
 * LEGAL NOTE: the names in [PlannedMentorRoster] are listed only to record the intended scope of a future
 * feature. ChessMaster is not affiliated with, sponsored by, or endorsed by any of these people. Any future
 * mentor content must be original, must be clearly labelled as such, and must not reproduce their
 * copyrighted videos, courses, books, or likenesses without a licence or written permission.
 */
data class Mentor(
    val id: String,
    val displayName: String,
    val isLicensed: Boolean,
)

data class Lesson(val id: String, val mentorId: String, val title: String, val body: String)

interface AcademyRepository {
    suspend fun mentors(): List<Mentor>
    suspend fun lessons(mentorId: String): List<Lesson>
}

object PlannedMentorRoster {
    /** Planned roster names only. Others will be selected later. Not a claim of affiliation or endorsement. */
    val names: List<String> = listOf(
        "Witty_Alien",
        "GothamChess",
        "Magnus Carlsen",
        "Hikaru Nakamura",
    )
}
