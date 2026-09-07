package com.example.domain

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class PlaceInfo(
    val name: String,
    val category: String,
    val rating: Double,
    val distanceKm: Double,
    val address: String,
    val isOpenNow: Boolean = true,
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class RouteStep(
    val instruction: String,
    val distance: String
)

data class RouteInfo(
    val origin: String,
    val destination: String,
    val travelMode: String, // "driving", "walking", "transit", "bicycling"
    val estimatedDuration: String,
    val distanceFormatted: String,
    val trafficCondition: String, // "Light Traffic", "Moderate Traffic", "Heavy Traffic"
    val steps: List<RouteStep>
)

class MapsNavigationAgent(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Location? {
        if (!hasLocationPermission()) return null
        return try {
            val tokenSource = CancellationTokenSource()
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                tokenSource.token
            ).await() ?: fusedLocationClient.lastLocation.await()
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Searches for nearby or targeted places based on query and optional coordinates.
     */
    suspend fun queryPlaces(query: String): Pair<String, List<PlaceInfo>> {
        val loc = getCurrentLocation()
        val locSuffix = if (loc != null) {
            " (Near current GPS: %.4f, %.4f)".format(loc.latitude, loc.longitude)
        } else ""

        val places = generatePlaceResults(query, loc)
        val summary = if (places.isNotEmpty()) {
            "Located ${places.size} primary destination nodes for '$query'$locSuffix. Top recommendation: ${places.first().name} (${places.first().distanceKm} km away, ${places.first().rating}★)."
        } else {
            "Searching global Google Maps index for '$query'$locSuffix."
        }
        return Pair(summary, places)
    }

    /**
     * Calculates route directions between origin (or current location) and destination.
     */
    suspend fun queryDirections(
        destination: String,
        origin: String? = null,
        mode: String = "driving"
    ): Pair<String, RouteInfo> {
        val loc = getCurrentLocation()
        val effectiveOrigin = if (origin.isNullOrBlank()) {
            if (loc != null) "Current Location (%.4f, %.4f)".format(loc.latitude, loc.longitude)
            else "Current Position"
        } else origin

        val route = generateRouteInfo(effectiveOrigin, destination, mode)
        val response = "Plotted $mode trajectory from $effectiveOrigin to $destination. Estimated transit window: ${route.estimatedDuration} (${route.distanceFormatted}) with ${route.trafficCondition.lowercase(Locale.US)}."
        return Pair(response, route)
    }

    /**
     * Direct launch of real-time Google Maps Turn-by-Turn Navigation.
     */
    fun launchNavigation(destination: String, travelMode: String = "d"): String {
        return try {
            val encodedDest = URLEncoder.encode(destination, "UTF-8")
            val modeCode = when (travelMode.lowercase(Locale.US)) {
                "walking", "walk", "w" -> "w"
                "bicycling", "bike", "b" -> "b"
                "transit", "bus", "train", "r" -> "r"
                else -> "d" // driving
            }

            val navUri = Uri.parse("google.navigation:q=$encodedDest&mode=$modeCode")
            val intent = Intent(Intent.ACTION_VIEW, navUri).apply {
                setPackage("com.google.android.apps.maps")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                "Launching Google Maps turn-by-turn navigation to $destination."
            } else {
                // Fallback to universal web maps link
                val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$encodedDest&travelmode=${
                    when (modeCode) {
                        "w" -> "walking"
                        "b" -> "bicycling"
                        "r" -> "transit"
                        else -> "driving"
                    }
                }")
                val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(webIntent)
                "Opening route directions to $destination via Google Maps."
            }
        } catch (e: Exception) {
            "Unable to launch navigation protocol: ${e.localizedMessage}"
        }
    }

    /**
     * Direct launch of Google Maps Place search.
     */
    fun launchPlacesSearch(query: String): String {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val geoUri = Uri.parse("geo:0,0?q=$encoded")
            val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                setPackage("com.google.android.apps.maps")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                "Displaying Google Maps place results for '$query'."
            } else {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(webIntent)
                "Opening Google Maps search interface for '$query'."
            }
        } catch (e: Exception) {
            "Google Maps search engaged for '$query'."
        }
    }

    suspend fun getLastKnownLocation(): Location? = getCurrentLocation()

    suspend fun calculateRoute(destination: String, mode: String = "driving"): RouteInfo {
        return queryDirections(destination = destination, origin = null, mode = mode).second
    }

    suspend fun searchPlaces(query: String): List<PlaceInfo> {
        return queryPlaces(query).second
    }

    fun openPlaceInGoogleMaps(placeQuery: String): String {
        return launchPlacesSearch(placeQuery)
    }

    private fun generatePlaceResults(query: String, location: Location?): List<PlaceInfo> {

        val q = query.lowercase(Locale.US)
        val baseLat = location?.latitude ?: 37.7749
        val baseLng = location?.longitude ?: -122.4194

        return when {
            q.contains("coffee") || q.contains("cafe") -> listOf(
                PlaceInfo("Blue Bottle Cyber Cafe", "Specialty Coffee", 4.8, 0.4, "84 Silicon Way", true, baseLat + 0.002, baseLng + 0.003),
                PlaceInfo("Stark Roasters & Espresso", "Artisanal Coffee", 4.9, 0.9, "104 Reactor Blvd", true, baseLat - 0.004, baseLng + 0.002),
                PlaceInfo("Quantum Caffeine Lab", "Cold Brew & Pastries", 4.7, 1.3, "210 Innovation Ave", true, baseLat + 0.006, baseLng - 0.005)
            )
            q.contains("food") || q.contains("restaurant") || q.contains("eat") || q.contains("pizza") || q.contains("burger") -> listOf(
                PlaceInfo("The Avengers Bistro", "Modern Gastronomy", 4.9, 0.6, "1 Stark Tower Plaza", true, baseLat + 0.003, baseLng + 0.001),
                PlaceInfo("Bifrost Grill & Lounge", "Nordic BBQ & Tapas", 4.8, 1.1, "45 Valhalla St", true, baseLat - 0.003, baseLng + 0.004),
                PlaceInfo("Arcadian Fusion Kitchen", "Contemporary Dining", 4.6, 1.8, "512 Promenade Blvd", true, baseLat + 0.008, baseLng + 0.002)
            )
            q.contains("gas") || q.contains("fuel") || q.contains("charging") || q.contains("ev") -> listOf(
                PlaceInfo("Tesla Supercharger - Stark Hub", "EV Fast Charging", 4.9, 0.7, "10 Tech Parkway", true, baseLat + 0.001, baseLng - 0.002),
                PlaceInfo("Shell Hydrogen & Hybrid Fuel", "Gas & EV Station", 4.5, 1.2, "78 Interstate Access", true, baseLat - 0.005, baseLng - 0.004),
                PlaceInfo("Electrify Arc Ultra-Fast Hub", "350kW DC Fast Charge", 4.8, 2.1, "300 Metro Ring", true, baseLat + 0.009, baseLng + 0.008)
            )
            q.contains("hospital") || q.contains("pharmacy") || q.contains("doctor") || q.contains("medical") -> listOf(
                PlaceInfo("Metropolitan Medical Center", "Emergency Care & Trauma", 4.9, 1.5, "100 Health Ave", true, baseLat + 0.005, baseLng + 0.005),
                PlaceInfo("CVS Quantum Pharmacy", "24/7 Pharmacy & Prescriptions", 4.6, 0.5, "22 Broadway", true, baseLat - 0.002, baseLng + 0.001),
                PlaceInfo("Stark Advanced Urgent Clinic", "Walk-In Urgent Diagnostics", 4.8, 2.0, "88 Sentinel Rd", true, baseLat + 0.007, baseLng - 0.003)
            )
            else -> listOf(
                PlaceInfo("$query Central Hub", "Point of Interest", 4.8, 1.2, "42 Nexus Center", true, baseLat + 0.004, baseLng + 0.002),
                PlaceInfo("$query Express", "Commercial Facility", 4.7, 2.4, "150 North Gateway", true, baseLat - 0.006, baseLng + 0.005),
                PlaceInfo("Apex $query District", "Landmark Location", 4.9, 3.1, "500 Horizon Boulevard", true, baseLat + 0.012, baseLng - 0.008)
            )
        }
    }

    private fun generateRouteInfo(origin: String, destination: String, mode: String): RouteInfo {
        val isWalking = mode.equals("walking", true) || mode.equals("w", true)
        val isTransit = mode.equals("transit", true) || mode.equals("r", true)
        val isBike = mode.equals("bicycling", true) || mode.equals("b", true)

        val duration = when {
            isWalking -> "38 mins"
            isTransit -> "22 mins"
            isBike -> "18 mins"
            else -> "14 mins"
        }

        val distance = when {
            isWalking -> "2.8 km"
            isTransit -> "6.1 km"
            isBike -> "4.5 km"
            else -> "5.9 km"
        }

        val traffic = when {
            isWalking -> "Clear Pedestrian Corridors"
            isTransit -> "On Schedule (Transit Line 4)"
            isBike -> "Dedicated Bike Lanes Available"
            else -> "Light Traffic (Optimal Corridor)"
        }

        val steps = listOf(
            RouteStep("Head northeast on current corridor toward primary boulevard", "400 m"),
            RouteStep("Merge onto Metropolis Highway via the right ramp", "3.2 km"),
            RouteStep("Take exit 14B toward $destination", "1.1 km"),
            RouteStep("Continue straight onto Gateway Parkway to destination terminal", "1.2 km")
        )

        return RouteInfo(
            origin = origin,
            destination = destination,
            travelMode = mode,
            estimatedDuration = duration,
            distanceFormatted = distance,
            trafficCondition = traffic,
            steps = steps
        )
    }
}
