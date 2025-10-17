package com.example.map_kelompok_b_uts.ui.profile

import android.widget.ToggleButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.map_kelompok_b_uts.ui.theme.MAPUTSTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Divider
import androidx.compose.material3.Switch
import androidx.compose.runtime.MutableState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.example.map_kelompok_b_uts.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.stylusHoverIcon
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.remember
import androidx.compose.material3.SwitchDefaults
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Output
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign


/**
 * Profile screen placeholder showing only the title text in the center.
 */

@Composable
fun getIconColor(isDarkMode: Boolean): Color{
    return if (isDarkMode){
        Color(0xFF5FD4A8)
    } else{
        Color(0xFF4CAF93)
    }
}

@Composable
fun ProfileScreen() {
    val darkModeEnabled = remember{ mutableStateOf(false) }
    val iconColor = getIconColor(darkModeEnabled.value)

    Column(modifier = Modifier
        .fillMaxSize()
        .padding(top = 16.dp)
    ) {
        Column(modifier = Modifier
            .padding(top = 35.dp)
            .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "Profile",
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp)
        }
        // Gambar untuk mendeskripsikan page profile
        Box(modifier = Modifier
            .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ){
            Image(
                painter = painterResource(id = R.drawable.profile_land),
                contentDescription = "Profile Picture",
                modifier = Modifier
                    .size(350.dp)
                    .clip(CircleShape)
                    .offset(y = (-40).dp),

                )
        }


        // Card untuk menampung identitas dari si user (nama, profil picture, dan email)
        Card(modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .offset(y = (-35).dp)
            .border(
                width = 1.dp,
                color = Color.Black,
                shape = RoundedCornerShape(16.dp)
            ),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(6.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Row(modifier = Modifier.padding(16.dp, )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.profile_pic),
                    contentDescription = "Profile Picture",
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Column(modifier = Modifier.padding(start = 15.dp, top = 6.dp)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Ben Arief", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(text = "benarief29@gmail.com", style = MaterialTheme.typography.bodyMedium)
                }

            }
        }

       Column(modifier = Modifier
           .fillMaxWidth()
           .padding(5.dp)
           .padding(top = 2.dp)
           .offset(y = (-35).dp)
       ) {

               Card(modifier = Modifier
                   .padding(2.dp)
                   .fillMaxWidth()
                   .padding(top = 7.dp),
                   colors = CardDefaults.cardColors(
                       containerColor = Color.Transparent
                   ),


               ) {
                   Row(modifier = Modifier.padding(13.dp)) {
                       Icon(
                           imageVector = Icons.Default.Nightlight,
                           contentDescription = "Notifications",
                           tint = MaterialTheme.colorScheme.onBackground,
                           modifier = Modifier
                               .size(28.dp)
                               .offset(y = 10.dp, x = 3.dp)
                               .rotate(-25f)
                       )
                       Text(
                           text = "Dark Mode", modifier = Modifier
                               .padding(5.dp, top = 13.dp)
                               .padding(start = 4.dp),
                           style = MaterialTheme.typography.bodyLarge,
                           fontSize = 20.sp,
                           fontWeight = FontWeight.Bold
                       )
                       Switch(
                           modifier = Modifier.padding(start = 140.dp),
                           checked = darkModeEnabled.value,
                           onCheckedChange = { darkModeEnabled.value = it },
                           colors = SwitchDefaults.colors(
                               checkedThumbColor = Color.White,
                               checkedTrackColor = Color.Green,
                               uncheckedThumbColor = Color.Gray,
                               uncheckedTrackColor = Color.White
                        )
                       )

                   }
               }


           Card(modifier = Modifier
               .padding(10.dp)
               .fillMaxWidth()
               .shadow(
                   elevation = 12.dp,
                   shape = RoundedCornerShape(16.dp),
                   ambientColor = Color.Black.copy(alpha = 0.15f),
                   spotColor = Color.Black.copy(alpha = 0.75f)
               ),
               shape = RoundedCornerShape(16.dp),
               colors = CardDefaults.cardColors(
                   containerColor = MaterialTheme.colorScheme.surface
               )
           ){
               Row(modifier = Modifier.padding(13.dp)){
                   Icon(
                       imageVector = Icons.Default.Settings,
                       contentDescription = "Notifications",
                       tint = iconColor,
                       modifier = Modifier
                           .size(28.dp)
                           .offset(y = 3.dp, x = 4.dp)
                   )
                   Text(text = "Settings",
                       modifier = Modifier.padding( 5.dp)
                           .padding(start = 4.dp),
                       fontSize = 19.sp)
               }

           }
            Card(modifier = Modifier
                .padding(10.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = Color.Black.copy(alpha = 0.15f),
                    spotColor = Color.Black.copy(alpha = 0.75f)
                ),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ){
                Row(modifier = Modifier.padding(13.dp)){
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Notifications",
                        tint = iconColor,
                        modifier = Modifier
                            .size(28.dp)
                            .offset(y = 3.dp, x = 4.dp)

                    )
                    Text(text = "About App",
                        modifier = Modifier.padding( 5.dp)
                            .padding(start = 4.dp),
                        fontSize = 19.sp)
                }

            }
           Card(modifier = Modifier
               .fillMaxWidth()
               .padding(10.dp)
               .shadow(
                   elevation = 12.dp,
                   shape = RoundedCornerShape(16.dp),
                   ambientColor = Color.Black.copy(alpha = 0.15f),
                   spotColor = Color.Black.copy(alpha = 0.75f)
               ),
               shape = RoundedCornerShape(16.dp),
               colors = CardDefaults.cardColors(
                   containerColor = MaterialTheme.colorScheme.surface
               )

           )

           {
               Row(modifier = Modifier.padding(13.dp)){
                   Icon(
                       imageVector = Icons.Default.Output,
                       contentDescription = "Notifications",
                       tint = iconColor,
                       modifier = Modifier
                           .size(28.dp)
                           .offset(y = 3.dp, x = 4.dp)
                   )
                   Text(text = "Log Out", modifier = Modifier
                       .padding( 5.dp)
                       .padding(start = 4.dp),
                       color = MaterialTheme.colorScheme.error
                   )
               }
           }
       }
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreview() {
    MAPUTSTheme (darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProfileScreen()
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreviewDark() {
    MAPUTSTheme (darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ProfileScreen()
        }
    }
}



