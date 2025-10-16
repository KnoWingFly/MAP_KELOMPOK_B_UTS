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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf


/**
 * Profile screen placeholder showing only the title text in the center.
 */
@Composable
fun ProfileScreen() {
    val darkModeEnabled = remember{ mutableStateOf(false) }
    Column(modifier = Modifier
        .fillMaxSize()
        .padding(top = 16.dp)
    ) {
        Card(modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(6.dp)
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
                Column(modifier = Modifier.padding(start = 10.dp, top = 5.dp)) {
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
       ) {

               Card(modifier = Modifier
                   .padding(2.dp)
                   .fillMaxWidth()
                   .padding(top = 7.dp),
                   colors = CardDefaults.cardColors(
                       containerColor = Color.Transparent
                   )

               ) {
                   Row(modifier = Modifier.padding(13.dp)) {
                       Image(
                           painter = painterResource(id = R.drawable.darkmode),
                           "settings_logo",
                           modifier = Modifier.size(35.dp).padding(start = 10.dp, top = 10.dp),
                           colorFilter = ColorFilter.tint(Color.Black)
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
                               checkedTrackColor = Color.Black,
                               uncheckedThumbColor = Color.Gray,
                               uncheckedTrackColor = Color.LightGray
                        )
                       )

                   }
               }


           Card(modifier = Modifier.padding(10.dp).fillMaxWidth()
           ){
               Row(modifier = Modifier.padding(13.dp)){
                   Image(
                       painter = painterResource(id = R.drawable.settings),
                       "settings_logo",
                       modifier = Modifier.size(35.dp).padding(start = 10.dp),
                       colorFilter = ColorFilter.tint(Color.Black)
                   )
                   Text(text = "Settings", modifier = Modifier.padding( 5.dp).padding(start = 4.dp))
               }

           }
            Card(modifier = Modifier.padding(10.dp).fillMaxWidth()
            ){
                Row(modifier = Modifier.padding(13.dp)){
                    Image(
                        painter = painterResource(id = R.drawable.about),
                        "settings_logo",
                        modifier = Modifier.size(35.dp).padding(start = 10.dp),
                    )
                    Text(text = "About App", modifier = Modifier.padding( 5.dp).padding(start = 4.dp))
                }

            }
           Card(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
               Row(modifier = Modifier.padding(13.dp)){
                   Image(
                       painter = painterResource(id = R.drawable.log_out),
                       "settings_logo",
                       modifier = Modifier.size(35.dp).padding(start = 10.dp),
                       colorFilter = ColorFilter.tint(Color.Red)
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



