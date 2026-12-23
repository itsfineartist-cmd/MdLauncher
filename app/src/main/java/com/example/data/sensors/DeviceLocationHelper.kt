package com.example.data.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class ResolvedDeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String?,
)

object DeviceLocationHelper {

    fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun getLastKnownDeviceLocation(context: Context): ResolvedDeviceLocation? =
        withContext(Dispatchers.IO) {
            if (!hasCoarseLocationPermission(context)) return@withContext null
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return@withContext null

            val providers = listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
            )
            var bestLocation: Location? = null
            for (provider in providers) {
                val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
                if (bestLocation == null || loc.time > bestLocation.time) {
                    bestLocation = loc
                }
            }
            val location = bestLocation ?: return@withContext null
            val city = reverseGeocodeCity(context, location.latitude, location.longitude)
            ResolvedDeviceLocation(
                latitude = location.latitude,
                longitude = location.longitude,
                cityName = city,
            )
        }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeCity(context: Context, lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val formatAddr = { addr: android.location.Address? ->
                if (addr == null) null
                else {
                    val city = addr.locality ?: addr.subAdminArea ?: addr.adminArea
                    if (city.isNullOrBlank()) null
                    else formatCompactLocationLabel(
                        city = city,
                        state = addr.adminArea,
                        countryCode = addr.countryCode,
                        countryName = addr.countryName,
                    )
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                var resolved: String? = null
                val latch = java.util.concurrent.CountDownLatch(1)
                geocoder.getFromLocation(lat, lon, 1) { addresses ->
                    resolved = formatAddr(addresses.firstOrNull())
                    latch.countDown()
                }
                latch.await(2, java.util.concurrent.TimeUnit.SECONDS)
                resolved
            } else {
                formatAddr(geocoder.getFromLocation(lat, lon, 1)?.firstOrNull())
            }
        }.getOrNull()
    }
}

private val knownStateCodes = mapOf(
    // India states & UTs
    "andhra pradesh" to "AP",
    "arunachal pradesh" to "AR",
    "assam" to "AS",
    "bihar" to "BR",
    "chhattisgarh" to "CG",
    "chattisgarh" to "CG",
    "goa" to "GA",
    "gujarat" to "GJ",
    "haryana" to "HR",
    "himachal pradesh" to "HP",
    "jharkhand" to "JH",
    "karnataka" to "KA",
    "kerala" to "KL",
    "madhya pradesh" to "MP",
    "maharashtra" to "MH",
    "manipur" to "MN",
    "meghalaya" to "ML",
    "mizoram" to "MZ",
    "nagaland" to "NL",
    "odisha" to "OD",
    "orissa" to "OD",
    "punjab" to "PB",
    "rajasthan" to "RJ",
    "sikkim" to "SK",
    "tamil nadu" to "TN",
    "telangana" to "TS",
    "tripura" to "TR",
    "uttar pradesh" to "UP",
    "uttarakhand" to "UK",
    "west bengal" to "WB",
    "delhi" to "DL",
    "national capital territory of delhi" to "DL",
    "jammu and kashmir" to "JK",
    "ladakh" to "LA",
    "chandigarh" to "CH",
    "puducherry" to "PY",
    // Common global regions
    "california" to "CA",
    "new york" to "NY",
    "texas" to "TX",
    "florida" to "FL",
    "washington" to "WA",
    "ontario" to "ON",
    "england" to "ENG",
    "scotland" to "SCT",
)

private val knownCountryCodes = mapOf(
    "india" to "IN",
    "saudi arabia" to "SA",
    "united arab emirates" to "AE",
    "uae" to "AE",
    "united states" to "US",
    "usa" to "US",
    "united kingdom" to "GB",
    "uk" to "GB",
    "pakistan" to "PK",
    "bangladesh" to "BD",
    "indonesia" to "ID",
    "malaysia" to "MY",
    "turkey" to "TR",
    "türkiye" to "TR",
    "egypt" to "EG",
    "qatar" to "QA",
    "oman" to "OM",
    "kuwait" to "KW",
    "bahrain" to "BH",
    "canada" to "CA",
    "australia" to "AU",
    "singapore" to "SG",
    "germany" to "DE",
    "france" to "FR",
    "japan" to "JP",
)

fun formatCompactLocationLabel(
    city: String,
    state: String? = null,
    countryCode: String? = null,
    countryName: String? = null,
): String {
    val cleanCity = city.trim()
    if (cleanCity.isEmpty()) return ""

    val cleanState = state?.trim().orEmpty()
    val stateShort = if (cleanState.isEmpty() || cleanState.equals(cleanCity, ignoreCase = true)) {
        ""
    } else {
        val key = cleanState.lowercase(Locale.ROOT)
        knownStateCodes[key] ?: run {
            val words = cleanState.split(" ", "-").filter { it.isNotBlank() }
            when {
                cleanState.length <= 3 && cleanState.all { it.isLetter() } -> cleanState.uppercase(Locale.ROOT)
                words.size >= 2 -> words.take(2).joinToString("") { it.first().uppercaseChar().toString() }
                else -> cleanState.take(2).uppercase(Locale.ROOT)
            }
        }
    }

    val rawCountryCode = countryCode?.trim().orEmpty()
    val rawCountryName = countryName?.trim().orEmpty()
    val countryShort = when {
        rawCountryCode.length == 2 && rawCountryCode.all { it.isLetter() } -> rawCountryCode.uppercase(Locale.ROOT)
        rawCountryName.isNotEmpty() -> {
            val key = rawCountryName.lowercase(Locale.ROOT)
            knownCountryCodes[key] ?: if (rawCountryName.length <= 3) {
                rawCountryName.uppercase(Locale.ROOT)
            } else {
                rawCountryName.take(2).uppercase(Locale.ROOT)
            }
        }
        else -> ""
    }

    return buildString {
        append(cleanCity)
        if (stateShort.isNotEmpty()) {
            append(' ')
            append(stateShort)
        }
        if (countryShort.isNotEmpty() && !countryShort.equals(stateShort, ignoreCase = true)) {
            append(' ')
            append(countryShort)
        }
    }
}

fun formatCompactLocationFromRegion(city: String, region: String): String {
    val parts = region.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val state = if (parts.size >= 2) parts.first() else null
    val country = parts.lastOrNull()
    return formatCompactLocationLabel(
        city = city,
        state = state,
        countryCode = if (country?.length == 2) country else null,
        countryName = country,
    )
}
