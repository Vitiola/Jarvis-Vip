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
            title = "CCSHAU Official Website & Notices",
            category = "University Exams",
            organization = "Chaudhary Charan Singh Haryana Agricultural University",
            url = "https://hau.ac.in",
            summary = "Official CCSHAU academic notices, exam schedules, admissions, and announcements."
        ),
        OfficialPortal(
            title = "ICAR Official Announcements",
            category = "Agriculture Exams",
            organization = "Indian Council of Agricultural Research",
            url = "https://icar.org.in",
            summary = "Official agricultural research notices, fellowships, AIEEA updates, and careers."
        ),
        OfficialPortal(
            title = "ASRB Agricultural Recruitment",
            category = "Agriculture Recruitment",
            organization = "Agricultural Scientists Recruitment Board",
            url = "https://asrb.org.in",
            summary = "ARS exams, NET schedules, scientist vacancies, and recruitment notices."
        ),
        OfficialPortal(
            title = "HPSC Haryana Public Service",
            category = "Government Jobs",
            organization = "Haryana Public Service Commission",
            url = "https://hpsc.gov.in",
            summary = "Official state recruitment notices including Agriculture Development Officer posts."
        ),
        OfficialPortal(
            title = "IBPS Agricultural Field Officer",
            category = "Agriculture Exams",
            organization = "Institute of Banking Personnel Selection",
            url = "https://www.ibps.in",
            summary = "Official IBPS Specialist Officer (AFO) notifications, dates, and results."
        ),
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
            title = "National Scholarship Portal",
            category = "Scholarships",
            organization = "Government of India",
            url = "https://scholarships.gov.in",
            summary = "Central and state scholarship schemes and official application windows."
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
