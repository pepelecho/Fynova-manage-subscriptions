package com.trama.fynova.core.designsystem

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.trama.fynova.R
import com.trama.fynova.domain.model.Category

/** Familia de categorías: agrupa las del selector. [hue] (0-360) da el color base de sus categorías. */
data class CategoryFamily(val key: String, @StringRes val nameRes: Int, val hue: Float)

/**
 * Categoría del catálogo. [key] es la clave estable que viaja en copias de seguridad e importaciones
 * (no se traduce ni se cambia nunca); [englishName] es el nombre de reserva que se guarda en la base de datos.
 */
data class CatalogCategory(
    val key: String,
    val family: CategoryFamily,
    @StringRes val nameRes: Int,
    val englishName: String,
    val colorArgb: Long,
)

/**
 * Catálogo de 70 categorías en 10 familias. Las categorías se crean en la base de datos solo cuando el usuario
 * las usa por primera vez ([toCategory]); así las copias de seguridad llevan únicamente las que existen.
 * Si añades o renombras una, actualiza también las 6 traducciones (lo comprueba CategoryCatalogTest).
 */
object CategoryCatalog {
    private val home = CategoryFamily("home_utilities", R.string.catfam_home_utilities, 215f)
    private val leisure = CategoryFamily("entertainment_leisure", R.string.catfam_entertainment_leisure, 280f)
    private val tech = CategoryFamily("tech_software", R.string.catfam_tech_software, 185f)
    private val finance = CategoryFamily("finance_insurance", R.string.catfam_finance_insurance, 145f)
    private val transport = CategoryFamily("transport", R.string.catfam_transport, 28f)
    private val health = CategoryFamily("health_wellness", R.string.catfam_health_wellness, 330f)
    private val food = CategoryFamily("food_shopping", R.string.catfam_food_shopping, 75f)
    private val education = CategoryFamily("education", R.string.catfam_education, 48f)
    private val services = CategoryFamily("personal_services", R.string.catfam_personal_services, 245f)
    private val travel = CategoryFamily("travel_other", R.string.catfam_travel_other, 12f)

    val families: List<CategoryFamily> = listOf(home, leisure, tech, finance, transport, health, food, education, services, travel)

    private class Row(val key: String, @StringRes val nameRes: Int, val english: String)

    private fun family(family: CategoryFamily, vararg rows: Row): List<CatalogCategory> = rows.mapIndexed { index, row ->
        // Dentro de cada familia el tono se mantiene y cambia el brillo, para distinguir las porciones del gráfico.
        val value = 0.95f - 0.34f * index / maxOf(rows.size - 1, 1)
        CatalogCategory(row.key, family, row.nameRes, row.english, Color.hsv(family.hue, 0.68f, value).toArgb().toLong() and 0xFFFFFFFFL)
    }

    private fun r(key: String, @StringRes nameRes: Int, english: String) = Row(key, nameRes, english)

    val all: List<CatalogCategory> =
        family(
            home,
            r("electricity", R.string.cat_electricity, "Electricity"),
            r("water", R.string.cat_water, "Water"),
            r("gas", R.string.cat_gas, "Gas"),
            r("internet", R.string.cat_internet, "Internet & fiber"),
            r("mobile_phone", R.string.cat_mobile_phone, "Mobile phone"),
            r("landline", R.string.cat_landline, "Landline"),
            r("rent_mortgage", R.string.cat_rent_mortgage, "Rent & mortgage"),
            r("community_fees", R.string.cat_community_fees, "Homeowners association"),
            r("home_insurance", R.string.cat_home_insurance, "Home insurance"),
        ) + family(
            leisure,
            r("streaming", R.string.cat_streaming, "Streaming platforms"),
            r("music_audio", R.string.cat_music_audio, "Music & audio"),
            r("cinema_tv", R.string.cat_cinema_tv, "Cinema & TV"),
            r("video_games", R.string.cat_video_games, "Video games"),
            r("gaming_subscriptions", R.string.cat_gaming_subscriptions, "Gaming subscriptions"),
            r("books_audiobooks", R.string.cat_books_audiobooks, "Books & audiobooks"),
            r("news_magazines", R.string.cat_news_magazines, "Magazines & digital press"),
            r("sports_entertainment", R.string.cat_sports_entertainment, "Sports & entertainment"),
            r("events_shows", R.string.cat_events_shows, "Events & shows"),
        ) + family(
            tech,
            r("software_apps", R.string.cat_software_apps, "Software & apps"),
            r("cloud_storage", R.string.cat_cloud_storage, "Cloud storage"),
            r("hosting", R.string.cat_hosting, "Hosting services"),
            r("domains_certificates", R.string.cat_domains_certificates, "Domains & certificates"),
            r("vpn_privacy", R.string.cat_vpn_privacy, "VPN & privacy"),
            r("antivirus_security", R.string.cat_antivirus_security, "Antivirus & cybersecurity"),
            r("artificial_intelligence", R.string.cat_artificial_intelligence, "Artificial intelligence"),
            r("development_services", R.string.cat_development_services, "Development services"),
            r("productivity_office", R.string.cat_productivity_office, "Productivity & office"),
            r("design_media", R.string.cat_design_media, "Design & media editing"),
        ) + family(
            finance,
            r("life_insurance", R.string.cat_life_insurance, "Life insurance"),
            r("health_insurance", R.string.cat_health_insurance, "Health insurance"),
            r("vehicle_insurance", R.string.cat_vehicle_insurance, "Vehicle insurance"),
            r("travel_insurance", R.string.cat_travel_insurance, "Travel insurance"),
            r("banking", R.string.cat_banking, "Banking services"),
            r("premium_cards", R.string.cat_premium_cards, "Premium cards & accounts"),
            r("loans_credit", R.string.cat_loans_credit, "Loans & credit"),
            r("investments", R.string.cat_investments, "Investments & financial platforms"),
            r("taxes_fees", R.string.cat_taxes_fees, "Taxes & fees"),
        ) + family(
            transport,
            r("public_transport", R.string.cat_public_transport, "Public transport"),
            r("fuel", R.string.cat_fuel, "Fuel"),
            r("parking_garage", R.string.cat_parking_garage, "Parking & garage"),
            r("tolls", R.string.cat_tolls, "Tolls & highways"),
            r("leasing_renting", R.string.cat_leasing_renting, "Vehicle renting & leasing"),
            r("vehicle_maintenance", R.string.cat_vehicle_maintenance, "Vehicle maintenance"),
            r("bikes_shared_mobility", R.string.cat_bikes_shared_mobility, "Bikes & shared mobility"),
        ) + family(
            health,
            r("gyms_sports_centers", R.string.cat_gyms_sports_centers, "Gyms & sports centers"),
            r("nutrition", R.string.cat_nutrition, "Nutrition & healthy eating"),
            r("mental_health", R.string.cat_mental_health, "Mental health & therapy"),
            r("medical_services", R.string.cat_medical_services, "Medical services"),
            r("pharmacy", R.string.cat_pharmacy, "Pharmacy & parapharmacy"),
            r("beauty_personal_care", R.string.cat_beauty_personal_care, "Beauty & personal care"),
            r("clinics_treatments", R.string.cat_clinics_treatments, "Clinics & treatments"),
        ) + family(
            food,
            r("supermarkets", R.string.cat_supermarkets, "Supermarkets & groceries"),
            r("food_delivery", R.string.cat_food_delivery, "Food delivery"),
            r("restaurants_gastro_clubs", R.string.cat_restaurants_gastro_clubs, "Restaurants & gastronomy clubs"),
            r("subscription_boxes", R.string.cat_subscription_boxes, "Subscription boxes"),
            r("recurring_purchases", R.string.cat_recurring_purchases, "Recurring purchases"),
            r("pet_products", R.string.cat_pet_products, "Pet products"),
        ) + family(
            education,
            r("online_courses", R.string.cat_online_courses, "Online courses & training"),
            r("educational_platforms", R.string.cat_educational_platforms, "Educational platforms"),
            r("languages", R.string.cat_languages, "Languages"),
            r("professional_certifications", R.string.cat_professional_certifications, "Professional certifications"),
            r("tutoring", R.string.cat_tutoring, "Tutoring & private lessons"),
        ) + family(
            services,
            r("home_cleaning", R.string.cat_home_cleaning, "Home cleaning & maintenance"),
            r("gardening", R.string.cat_gardening, "Gardening"),
            r("laundry", R.string.cat_laundry, "Laundry services"),
            r("advisory_accounting", R.string.cat_advisory_accounting, "Advisory & accounting"),
            r("professional_services", R.string.cat_professional_services, "Professional services"),
            r("memberships_associations", R.string.cat_memberships_associations, "Memberships & associations"),
        ) + family(
            travel,
            r("hotels_lodging", R.string.cat_hotels_lodging, "Hotels & lodging"),
            r("travel_tourism", R.string.cat_travel_tourism, "Travel & tourism subscriptions"),
        )

    private val byKey: Map<String, CatalogCategory> = all.associateBy { it.key }

    fun find(key: String?): CatalogCategory? = key?.let(byKey::get)

    /** Categoría lista para guardar en la base de datos la primera vez que el usuario la elige. */
    fun CatalogCategory.toCategory() = Category(id = 0, name = englishName, colorArgb = colorArgb, isDefault = true, key = key)
}
