package com.roadwatch.nativeapp.ui.report

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.roadwatch.nativeapp.ui.map.OSMMapView
import com.roadwatch.nativeapp.ui.theme.RoadWatchTheme
import org.osmdroid.util.GeoPoint

// Map from city to coordinates for Map auto-centering
val CITY_COORDINATES = mapOf(
    "Mumbai" to GeoPoint(19.0760, 72.8777),
    "Pune" to GeoPoint(18.5204, 73.8567),
    "Nagpur" to GeoPoint(21.1458, 79.0882),
    "New Delhi" to GeoPoint(28.6139, 77.2090),
    "Noida" to GeoPoint(28.5355, 77.3910),
    "Gurugram" to GeoPoint(28.4595, 77.0266),
    "Bengaluru" to GeoPoint(12.9716, 77.5946),
    "Mysuru" to GeoPoint(12.2958, 76.6394),
    "Hyderabad" to GeoPoint(17.3850, 78.4867),
    "Chennai" to GeoPoint(13.0827, 80.2707),
    "Coimbatore" to GeoPoint(11.0168, 76.9558),
    "Kolkata" to GeoPoint(22.5726, 88.3639),
    "Ahmedabad" to GeoPoint(23.0225, 72.5714),
    "Surat" to GeoPoint(21.1702, 72.8311)
)

val STATES_CITIES = mapOf(
    "Maharashtra" to listOf("Mumbai", "Pune", "Nagpur"),
    "Delhi" to listOf("New Delhi", "Noida", "Gurugram"),
    "Karnataka" to listOf("Bengaluru", "Mysuru"),
    "Telangana" to listOf("Hyderabad"),
    "Tamil Nadu" to listOf("Chennai", "Coimbatore"),
    "West Bengal" to listOf("Kolkata"),
    "Gujarat" to listOf("Ahmedabad", "Surat")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(viewModel: ReportViewModel = hiltViewModel()) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var severity by remember { mutableStateOf("low") }
    var state by remember { mutableStateOf("Maharashtra") }
    var city by remember { mutableStateOf("Mumbai") }
    var area by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var mapCenter by remember { mutableStateOf(GeoPoint(19.0760, 72.8777)) }
    
    var severityExpanded by remember { mutableStateOf(false) }
    var stateExpanded by remember { mutableStateOf(false) }
    var cityExpanded by remember { mutableStateOf(false) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    
    val isSubmitting by viewModel.isSubmitting.collectAsState()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        selectedImageUri = uri
    }

    val severities = mapOf(
        "critical" to "Critical (Immediate danger)",
        "moderate" to "Moderate (Needs repair soon)",
        "low" to "Low (Minor damage)"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Surface(
            color = RoadWatchTheme.colors.surface,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, RoadWatchTheme.colors.border)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header
                Text(
                    text = "Report an Issue",
                    style = MaterialTheme.typography.headlineLarge,
                    color = RoadWatchTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Help us fix the city by providing details about the road damage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RoadWatchTheme.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(24.dp))

                // Issue Details section
                Text(
                    text = "Issue Details",
                    style = MaterialTheme.typography.titleMedium,
                    color = RoadWatchTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    placeholder = { Text("e.g., Deep pothole on SV Road") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    placeholder = { Text("Describe the exact location, size of the damage...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Severity
                ExposedDropdownMenuBox(
                    expanded = severityExpanded,
                    onExpandedChange = { severityExpanded = !severityExpanded }
                ) {
                    OutlinedTextField(
                        value = severities[severity] ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Severity") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = severityExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = severityExpanded,
                        onDismissRequest = { severityExpanded = false }
                    ) {
                        severities.forEach { (key, displayValue) ->
                            DropdownMenuItem(
                                text = { Text(displayValue) },
                                onClick = {
                                    severity = key
                                    severityExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                // State
                ExposedDropdownMenuBox(
                    expanded = stateExpanded,
                    onExpandedChange = { stateExpanded = !stateExpanded }
                ) {
                    OutlinedTextField(
                        value = state,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("State") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = stateExpanded,
                        onDismissRequest = { stateExpanded = false }
                    ) {
                        STATES_CITIES.keys.forEach { stateName ->
                            DropdownMenuItem(
                                text = { Text(stateName) },
                                onClick = {
                                    state = stateName
                                    city = STATES_CITIES[stateName]?.firstOrNull() ?: ""
                                    CITY_COORDINATES[city]?.let { mapCenter = it }
                                    stateExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                // City
                ExposedDropdownMenuBox(
                    expanded = cityExpanded,
                    onExpandedChange = { cityExpanded = !cityExpanded }
                ) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("City") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cityExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = cityExpanded,
                        onDismissRequest = { cityExpanded = false }
                    ) {
                        STATES_CITIES[state]?.forEach { cityName ->
                            DropdownMenuItem(
                                text = { Text(cityName) },
                                onClick = {
                                    city = cityName
                                    CITY_COORDINATES[city]?.let { mapCenter = it }
                                    cityExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("Area") },
                    placeholder = { Text("e.g., Andheri West") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(24.dp))

                // Location Picker section
                Text(
                    text = "Select Location",
                    style = MaterialTheme.typography.titleMedium,
                    color = RoadWatchTheme.colors.textPrimary
                )
                val permissionsLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { permissions ->
                    if (permissions.getOrDefault(android.Manifest.permission.ACCESS_FINE_LOCATION, false) ||
                        permissions.getOrDefault(android.Manifest.permission.ACCESS_COARSE_LOCATION, false)) {
                        
                        val fusedLocationClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context)
                        try {
                            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                                if (location != null) {
                                    mapCenter = GeoPoint(location.latitude, location.longitude)
                                }
                            }
                        } catch (e: SecurityException) {
                            e.printStackTrace()
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        permissionsLauncher.launch(
                            arrayOf(
                                android.Manifest.permission.ACCESS_FINE_LOCATION,
                                android.Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Use My Location")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    OSMMapView(
                        modifier = Modifier.fillMaxSize(),
                        centerLocation = mapCenter,
                        onMapCenterChanged = { newCenter -> mapCenter = newCenter }
                    )
                    // Center crosshair overlay
                    Icon(
                        Icons.Filled.LocationOn,
                        contentDescription = "Center",
                        modifier = Modifier.align(Alignment.Center).padding(bottom = 24.dp), // offset for pin effect
                        tint = RoadWatchTheme.colors.danger
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))

                // Photo Evidence section
                Text(
                    text = "Photo Evidence",
                    style = MaterialTheme.typography.titleMedium,
                    color = RoadWatchTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (selectedImageUri == null) {
                    Surface(
                        color = RoadWatchTheme.colors.elevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clickable { imagePicker.launch("image/*") }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = RoadWatchTheme.colors.textSecondary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Tap to attach a photo", color = RoadWatchTheme.colors.textSecondary)
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { imagePicker.launch("image/*") }
                    ) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Selected photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.3f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Tap to change", color = Color.White)
                        }
                        IconButton(
                            onClick = { selectedImageUri = null },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove", tint = Color.White)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))

                if (errorMessage != null) {
                    Text(errorMessage!!, color = RoadWatchTheme.colors.danger)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (successMessage != null) {
                    Text(successMessage!!, color = RoadWatchTheme.colors.success)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Action buttons
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = {
                            title = ""
                            description = ""
                            area = ""
                            selectedImageUri = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            errorMessage = null
                            successMessage = null
                            viewModel.submitReport(
                                context = context,
                                title = title,
                                description = description,
                                severity = severity,
                                state = state,
                                city = city,
                                area = area,
                                lat = mapCenter.latitude,
                                lng = mapCenter.longitude,
                                imageUri = selectedImageUri,
                                onSuccess = {
                                    successMessage = "Report submitted successfully!"
                                    title = ""
                                    description = ""
                                    area = ""
                                    selectedImageUri = null
                                },
                                onError = { errorMessage = it }
                            )
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = RoadWatchTheme.colors.primary)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = androidx.compose.ui.graphics.Color.White)
                        } else {
                            Text("Submit Report", color = androidx.compose.ui.graphics.Color.White)
                        }
                    }
                }
            }
        }
    }
}
