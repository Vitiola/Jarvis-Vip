package com.jarvis.personalassistant.core.opportunities

data class OfficialPortal(
    val title: String,
    val category: String,
    val organization: String,
    val url: String,
    val summary: String
)

/**
 * Verified official public portals only.
 * JARVIS never fabricates exam notifications, recruitment counts, or deadlines.
 */
object OfficialOpportunityPortals {
    val portals: List<OfficialPortal> = listOf(
        OfficialPortal(
            title = "UPSC Official Recruitment & Exams",
            category = "Government Exams",
            organization = "Union Public Service Commission",
            url = "https://upsc.gov.in",
            summary = "Official examination calendars, notifications, and admit cards."
        ),
        OfficialPortal(
            title = "SSC Examination Portal",
            category = "Government Exams",
            organization = "Staff Selection Commission",
            url = "https://ssc.gov.in",
            summary = "Official SSC notices, recruitment schedules, and results."
        ),
        OfficialPortal(
            title = "ICAR Official Announcements",
            category = "Agriculture Recruitment",
            organization = "Indian Council of Agricultural Research",
            url = "https://icar.org.in",
            summary = "Official agricultural research notices, fellowships, and careers."
        ),
        OfficialPortal(
            title = "ASRB Agricultural Recruitment",
            category = "Agriculture Recruitment",
            organization = "Agricultural Scientists Recruitment Board",
            url = "https://asrb.org.in",
            summary = "ARS exams, scientist vacancies, and recruitment announcements."
        ),
        OfficialPortal(
            title = "National Scholarship Portal",
            category = "Scholarships",
            organization = "Government of India",
            url = "https://scholarships.gov.in",
            summary = "Central and state scholarship schemes and application windows."
        ),
        OfficialPortal(
            title = "IndiaBioscience Careers & Grants",
            category = "Research Opportunities",
            organization = "IndiaBioscience",
            url = "https://indiabioscience.org",
            summary = "Verified life-science & agriculture research positions, internships, and grants."
        )
    )
}
