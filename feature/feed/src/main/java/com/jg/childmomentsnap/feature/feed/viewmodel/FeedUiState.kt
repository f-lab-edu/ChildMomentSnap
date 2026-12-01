package com.jg.childmomentsnap.feature.feed.viewmodel

import com.jg.childmomentsnap.core.common.util.DateUtils
import com.jg.childmomentsnap.core.model.Diary
import com.jg.childmomentsnap.core.model.User
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * 캘린더 화면의 UI 상태
 *
 * @property yearMonth 현재 표시 중인 연도와 월
 * @property calendarDays 달력 그리드에 표시될 날짜 목록
 * @property selectedDate 사용자가 선택한 날짜
 */
data class FeedUiState(
    val user: User? = null,
    val selectedDate: LocalDate? = null,
    val currentMonth: YearMonth = YearMonth.now(),
    val diaries: Map<LocalDate, List<Diary>> = emptyMap(),
    // Expanded state for calendar
    val isCalendarExpanded: Boolean = false,
    // Flattened list of diaries for the feed
    val feedList: List<Diary> = emptyList(),
    // Calendar Data (Pre-calculated in ViewModel)
    val weeklyDays: List<LocalDate> = emptyList(),
    val monthlyDays: List<LocalDate?> = emptyList(), // Null represents empty grid cells if any, or just Logic handle

    val isSearchMode: Boolean = false,
    val searchQuery: String = "",
    val searchResults: List<Diary> = emptyList(),
    val isYearMonthPickerVisible: Boolean = false
)

sealed interface FeedSideEffect {
    data class NavigateToDetail(val diaryId: Long) : FeedSideEffect
    data object NavigateToCamera : FeedSideEffect
    data class NavigateToWrite(val date: LocalDate) : FeedSideEffect
}

/** 일기를 쓴 날의 개월 수. 날짜를 읽을 수 없거나 생일 전에 쓴 일기면 null. */
internal fun babyAgeInMonths(birthDay: String, diaryDate: String): Long? {
    val birth = runCatching { LocalDate.parse(birthDay) }.getOrNull() ?: return null
    val written = DateUtils.parseDateOrNull(diaryDate)?.toLocalDate() ?: return null
    return if (birth > written) null else ChronoUnit.MONTHS.between(birth, written)
}
