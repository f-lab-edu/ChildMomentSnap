package com.jg.childmomentsnap.feature.feed.screen

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jg.childmomentsnap.core.model.Diary
import com.jg.childmomentsnap.core.model.User
import com.jg.childmomentsnap.core.model.enums.RoleType
import com.jg.childmomentsnap.core.ui.theme.MomentsTheme
import com.jg.childmomentsnap.feature.feed.viewmodel.babyAgeInMonths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FeedProfileTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val user = User(
        id = 7, roleType = RoleType.OTHER, babyName = "로아", birthDay = "2025-01-15",
        isPregnant = false, customRoleName = "이모"
    )

    @Test fun profileIconOpensTheProfile() {
        var clicks = 0
        compose.setContent {
            MomentsTheme {
                MomentsTopAppBar(
                    isSearchMode = false,
                    onSearchModeChange = {},
                    searchQuery = "",
                    onSearchQueryChange = {},
                    onProfileClick = { clicks++ }
                )
            }
        }
        compose.onNodeWithContentDescription("프로필").performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
    }

    @Test fun diaryCardShowsTheRoleNameAndAgeWhenItWasWritten() {
        showCard(user)
        compose.onNodeWithText("이모").assertIsDisplayed()
        compose.onNodeWithText("로아 · 11개월").assertIsDisplayed()
    }

    @Test fun anInvalidBirthDateShowsOnlyTheName() {
        showCard(user.copy(birthDay = "2025-02-30"))
        compose.onNodeWithText("로아").assertIsDisplayed()
    }

    @Test fun ageIsHiddenWhenEitherDateIsUnusable() {
        assertEquals(0L, babyAgeInMonths("2026-01-14", "2026-01-14 12:00:00"))
        assertNull(babyAgeInMonths("2026-01-15", "2026-01-14 12:00:00"))
        assertNull(babyAgeInMonths("", "2026-01-14 12:00:00"))
        assertNull(babyAgeInMonths("2025.01.15", "2026-01-14 12:00:00"))
        assertNull(babyAgeInMonths("2025-01-15", "wrong-date"))
    }

    private fun showCard(user: User) {
        compose.setContent {
            MomentsTheme {
                MomentFeedItem(
                    moment = Diary(
                        id = 1, date = "2026-01-14 12:00:00", content = "일기",
                        imagePath = "", isFavorite = false
                    ),
                    onLikeClick = { _, _ -> },
                    user = user
                )
            }
        }
    }
}
