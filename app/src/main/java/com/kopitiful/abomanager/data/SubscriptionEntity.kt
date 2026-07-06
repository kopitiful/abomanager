package com.kopitiful.abomanager.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val price: Double,
    val currency: String = "EUR",
    // MONTHLY, YEARLY, WEEKLY, QUARTERLY (3M), BIANNUAL (6M), BIENNIAL (2J)
    val billingCycle: String,
    val nextBillingDate: Long,
    val isTrial: Boolean = false,
    val trialEndDate: Long? = null,
    val category: String = "Allgemein",
    val sharedWithCount: Int = 1,
    val priceHistoryJson: String = "[]",
    val isActive: Boolean = true,
    val isPaused: Boolean = false
) {
    val effectivePrice: Double
        get() = if (sharedWithCount > 1) price / sharedWithCount else price

    val monthlyEquivalent: Double
        get() = when (billingCycle) {
            "MONTHLY"   -> effectivePrice
            "YEARLY"    -> effectivePrice / 12.0
            "WEEKLY"    -> effectivePrice * 4.33
            "QUARTERLY" -> effectivePrice / 3.0
            "BIANNUAL"  -> effectivePrice / 6.0
            "BIENNIAL"  -> effectivePrice / 24.0
            else        -> effectivePrice
        }

    val daysUntilNextBilling: Long
        get() = (nextBillingDate - System.currentTimeMillis()) / (1000 * 60 * 60 * 24)
}
