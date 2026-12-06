package io.github.ddauriz97.documenti.ui.screens

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ddauriz97.documenti.R
import io.github.ddauriz97.documenti.data.Person

/** Immagine preimpostata per una persona o un veicolo (disegni in res/drawable/avatar_*.xml). */
data class AvatarPreset(val key: String, @DrawableRes val image: Int, @StringRes val label: Int)

object Avatars {
    val people = listOf(
        AvatarPreset("fox", R.drawable.avatar_fox, R.string.avatar_fox),
        AvatarPreset("cat", R.drawable.avatar_cat, R.string.avatar_cat),
        AvatarPreset("dog", R.drawable.avatar_dog, R.string.avatar_dog),
        AvatarPreset("bear", R.drawable.avatar_bear, R.string.avatar_bear),
        AvatarPreset("panda", R.drawable.avatar_panda, R.string.avatar_panda),
        AvatarPreset("rabbit", R.drawable.avatar_rabbit, R.string.avatar_rabbit),
        AvatarPreset("owl", R.drawable.avatar_owl, R.string.avatar_owl),
        AvatarPreset("penguin", R.drawable.avatar_penguin, R.string.avatar_penguin),
        AvatarPreset("lion", R.drawable.avatar_lion, R.string.avatar_lion),
        AvatarPreset("koala", R.drawable.avatar_koala, R.string.avatar_koala),
        AvatarPreset("frog", R.drawable.avatar_frog, R.string.avatar_frog),
        AvatarPreset("hedgehog", R.drawable.avatar_hedgehog, R.string.avatar_hedgehog),
    )
    val vehicles = listOf(
        AvatarPreset("car", R.drawable.avatar_car, R.string.avatar_car),
        AvatarPreset("motorbike", R.drawable.avatar_motorbike, R.string.avatar_motorbike),
        AvatarPreset("scooter", R.drawable.avatar_scooter, R.string.avatar_scooter),
        AvatarPreset("van", R.drawable.avatar_van, R.string.avatar_van),
        AvatarPreset("camper", R.drawable.avatar_camper, R.string.avatar_camper),
        AvatarPreset("sailboat", R.drawable.avatar_sailboat, R.string.avatar_sailboat),
    )
    private val all = (people + vehicles).associateBy { it.key }

    fun find(key: String?): AvatarPreset? = key?.let { all[it] }
}

/** Scelta dell'immagine: la prima voce è quella classica (iniziale o icona), poi i disegni. */
@Composable
fun AvatarPicker(preview: Person, vehicle: Boolean, selected: String?, onSelect: (String?) -> Unit) {
    val options = listOf<AvatarPreset?>(null) + if (vehicle) Avatars.vehicles else Avatars.people
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.avatar_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            items(options, key = { it?.key ?: "" }) { option ->
                val isSelected = option?.key == selected || (option == null && Avatars.find(selected) == null)
                val label = stringResource(option?.label ?: if (vehicle) R.string.avatar_icon else R.string.avatar_initial)
                Box(
                    Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (isSelected) 3.dp else 0.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = CircleShape,
                        )
                        .clickable(role = Role.RadioButton) { onSelect(option?.key) }
                        .semantics {
                            contentDescription = label
                            this.selected = isSelected
                        }
                        .padding(5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (option == null) {
                        PersonAvatar(preview.copy(avatar = null), size = 50.dp)
                    } else {
                        AvatarImage(option, 50.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun AvatarImage(preset: AvatarPreset, size: Dp) {
    Image(
        painter = painterResource(preset.image),
        contentDescription = null,
        modifier = Modifier
            .size(size)
            .clip(CircleShape),
    )
}
