package com.example.cookerwhistledetector

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.application
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.request.ImageRequest
import com.example.cookerwhistledetector.notifications.NotificationStateRepository
import com.example.cookerwhistledetector.ui.theme.components.SelectInput
import com.example.cookerwhistledetector.ui.theme.components.SelectOption

@Composable
fun AudioRecordingScreen(
    navController: NavHostController, context: Context, audioViewModel: AudioViewModel = viewModel()
) {
    // Get the current context
    val context = LocalContext.current

    val isListening by audioViewModel.isListening.collectAsStateWithLifecycle()
    val count by audioViewModel.whistleCount.collectAsStateWithLifecycle()
    val targetCount by audioViewModel.targetCount.collectAsStateWithLifecycle()
    val serviceState by audioViewModel.serviceState.collectAsStateWithLifecycle()

    var showDialog by remember { mutableStateOf(false) }


    // State for the RECORD AUDIO permission
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Create a permission launcher
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(), onResult = { isGranted ->
            hasPermission = isGranted
        })

    val imageLoader = ImageLoader.Builder(context).components {
        add(GifDecoder.Factory())
    }.build()
    val selectOptions = (1..20).map { SelectOption(label = it.toString(), value = it.toString()) }
    LaunchedEffect(count, targetCount) {
        println("LaunchedEffect triggered because count is now: $count $targetCount")
        if (isListening) {
            Intent(context, CookerWhistleDetectorService::class.java).also {
                it.action = CookerWhistleDetectorService.Actions.UPDATE.toString()
                it.putExtra("targetCount", targetCount.value.toInt())
                it.putExtra("currentCount", count)
                context.startService(it)
            }
        }
        if (count == targetCount.value.toInt()) {
            println("Ring the alarm")
            showDialog = true
            audioViewModel.audioPlayer.play()
            audioViewModel.reset()
            audioViewModel.stopListening()
        }
    }

    LaunchedEffect(serviceState) {
        if (serviceState == CookerWhistleDetectorService.ServiceState.STOP_REQUESTED) {
            audioViewModel.reset()
            audioViewModel.stopListening()
            Intent(context, CookerWhistleDetectorService::class.java).also {
                it.action = CookerWhistleDetectorService.Actions.STOP.toString()
                context.startService(it)
            }
            NotificationStateRepository.updateServiceState(CookerWhistleDetectorService.ServiceState.STOPPED)
        }
    }


    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {

        Text(
            text = stringResource(R.string.app_title),
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 1.em,
            color = MaterialTheme.colorScheme.primary
        )

        AsyncImage(
            model = ImageRequest.Builder(context).data(R.drawable.flow_1).build(),
            imageLoader = imageLoader,
            contentDescription = stringResource(R.string.app_cooker_description),
            modifier = Modifier.size(200.dp, 200.dp)
        )


        if (!isListening) {
            Button(onClick = {
                if (!hasPermission) {
                    launcher.launch(Manifest.permission.RECORD_AUDIO)
                } else {
                    audioViewModel.startListening()
                    Intent(
                        audioViewModel.application.applicationContext,
                        CookerWhistleDetectorService::class.java
                    ).also {
                        it.action = CookerWhistleDetectorService.Actions.START.toString()
                        it.putExtra("targetCount", targetCount.value.toInt())
                        context.startService(it)
                    }
                }
            }) {
                Text(
                    text = stringResource(R.string.button_start),
                )
            }
        } else {
            Button(onClick = {
                audioViewModel.stopListening()
                Intent(
                    context, CookerWhistleDetectorService::class.java
                ).also {
                    it.action = CookerWhistleDetectorService.Actions.STOP.toString()
                    context.startService(it)
                }
            }) {
                Text(
                    text = stringResource(R.string.button_stop),
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceAround,
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp, 0.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text("Current count", color = MaterialTheme.colorScheme.primary)
                Text(
                    count.toString(),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp
                )
            }
            Column(
                modifier = Modifier.weight(1f)
            ) {
                SelectInput(
                    selectedItem = targetCount,
                    options = selectOptions,
                    onOptionSelected = { selectedOpt ->
                        audioViewModel.updateTargetCount(selectedOpt)
                    })
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Button(onClick = {
            audioViewModel.reset()
        }) {
            Text("Reset")
        }
//        Button(onClick = {
//            audioViewModel.increaseCount()
//        }) {
//            Text("Inc")
//        }
//
//        Button(onClick = {
//            navController.navigate(NavigationItem.AudioVisualize.route)
//        }) {
//            Text("Navigate to Audio Viz")
//        }


        if (showDialog) {
            AlertDialog(icon = { }, title = {
                Text(text = "Target reached")
            }, text = {
                Text(text = "You cooker whistles are completed. Please switch off the gas. With Love from Manasa Husband")
            }, onDismissRequest = { }, confirmButton = { }, dismissButton = {
                Button(
                    onClick = {
                        NotificationStateRepository.updateServiceState(
                            CookerWhistleDetectorService.ServiceState.STOP_REQUESTED
                        )
                        showDialog = false
                        audioViewModel.audioPlayer.stop()
                    }) {
                    Text("Dismiss")
                }
            })
        }
    }
}
