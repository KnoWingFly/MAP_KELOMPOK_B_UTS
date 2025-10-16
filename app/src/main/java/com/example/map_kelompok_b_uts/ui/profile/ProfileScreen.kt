package com.example.map_kelompok_b_uts.ui.profile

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.example.map_kelompok_b_uts.R


/**
 * Profile screen placeholder showing only the title text in the center.
 */
@Composable
fun ProfileScreen() {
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
            Card(modifier = Modifier.padding(10.dp).fillMaxWidth()
            ){
                Row(modifier = Modifier.padding(13.dp)){
                    Image(
                        painter = painterResource(id = R.drawable.settings),
                        "settings_logo",
                        modifier = Modifier.size(35.dp).padding(start = 10.dp),
                    )
                    Text(text = "Settings", modifier = Modifier.padding( 5.dp))
                }

            }
           Card(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
               Row(modifier = Modifier.padding(13.dp)){
                   Image(
                       painter = painterResource(id = R.drawable.log_out),
                       "settings_logo",
                       modifier = Modifier.size(35.dp).padding(start = 10.dp),
                   )
                   Text(text = "Log Out", modifier = Modifier.padding( 5.dp))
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



