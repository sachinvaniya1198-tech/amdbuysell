package com.amdbuysell.app.ui.post

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.amdbuysell.app.core.*
import com.amdbuysell.app.data.AdRepository
import com.amdbuysell.app.data.AuthRepository
import com.amdbuysell.app.data.ImageUploader
import com.amdbuysell.app.domain.model.Ad
import com.amdbuysell.app.ui.components.BackTopBar
import com.amdbuysell.app.ui.components.Dropdown
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PostUi(
    val title: String = "", val description: String = "", val price: String = "", val negotiable: Boolean = true,
    val category: Category? = null, val condition: Condition = Condition.GOOD, val locality: String = "",
    val existingUrls: List<String> = emptyList(), val newImages: List<Uri> = emptyList(),
    val submitting: Boolean = false, val error: String? = null, val showErrors: Boolean = false,
)

@HiltViewModel
class PostAdViewModel @Inject constructor(
    handle: SavedStateHandle, private val ads: AdRepository, private val auth: AuthRepository, private val uploader: ImageUploader,
) : ViewModel() {
    private val editId: String? = handle["editId"]
    private val _ui = MutableStateFlow(PostUi())
    val ui = _ui.asStateFlow()
    val isEdit get() = editId != null
    private var original: Ad? = null

    init {
        editId?.let { id -> viewModelScope.launch {
            ads.get(id).onSuccess { a ->
                original = a
                _ui.value = PostUi(a.title, a.description, a.price.toString(), a.negotiable,
                    runCatching { Category.valueOf(a.category) }.getOrNull(),
                    Condition.entries.firstOrNull { it.label == a.condition } ?: Condition.GOOD, a.locality, existingUrls = a.imageUrls)
            }
        } }
    }

    fun edit(block: PostUi.() -> PostUi) = _ui.update(block)

    fun addImages(uris: List<Uri>) = _ui.update {
        it.copy(newImages = (it.newImages + uris).take(Limits.MAX_IMAGES - it.existingUrls.size))
    }

    fun validate(s: PostUi): String? =
        Validators.titleError(s.title) ?: Validators.descriptionError(s.description) ?: Validators.priceError(s.price)
            ?: if (s.category == null) "Select a category" else if (s.locality.isBlank()) "Select your locality"
            else if (s.existingUrls.size + s.newImages.size == 0) "Add at least one photo" else null

    fun submit(onDone: () -> Unit) {
        val s = _ui.value
        val err = validate(s)
        if (err != null) { _ui.update { it.copy(error = err, showErrors = true) }; return }
        val user = auth.currentUser ?: return
        viewModelScope.launch {
            _ui.update { it.copy(submitting = true, error = null) }
            val uploaded = s.newImages.map { async { uploader.upload(it) } }.awaitAll()
            uploaded.firstOrNull { it.isFailure }?.let { f ->
                _ui.update { it.copy(submitting = false, error = f.exceptionOrNull()?.message) }; return@launch
            }
            val urls = s.existingUrls + uploaded.map { it.getOrThrow() }
            val base = (original ?: Ad(ownerId = user.uid, ownerName = user.displayName.orEmpty())).copy(
                title = s.title.trim(), description = s.description.trim(), price = s.price.toLong(), negotiable = s.negotiable,
                category = s.category!!.name, condition = s.condition.label, locality = s.locality, imageUrls = urls,
            )
            val r = if (isEdit) ads.update(base).map { } else ads.create(base).map { }
            r.onSuccess { onDone() }.onFailure { e -> _ui.update { it.copy(submitting = false, error = e.message) } }
        }
    }
}

@Composable
fun PostAdScreen(onBack: () -> Unit, onDone: () -> Unit, vm: PostAdViewModel = hiltViewModel()) {
    val s by vm.ui.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(Limits.MAX_IMAGES)) { vm.addImages(it) }
    Scaffold(topBar = { BackTopBar(if (vm.isEdit) "Edit ad" else "Post your ad", onBack) }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Dropdown("Category", s.category?.label.orEmpty(), Category.entries, { it.label }, { c -> vm.edit { copy(category = c) } })
            OutlinedTextField(s.title, { v -> vm.edit { copy(title = v) } }, label = { Text("Ad title") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                isError = s.showErrors && Validators.titleError(s.title) != null, supportingText = { Text("${s.title.length}/${Limits.TITLE_MAX}") })
            OutlinedTextField(s.description, { v -> vm.edit { copy(description = v) } }, label = { Text("Description") }, minLines = 4, modifier = Modifier.fillMaxWidth(),
                isError = s.showErrors && Validators.descriptionError(s.description) != null, supportingText = { Text("${s.description.length}/${Limits.DESC_MAX}") })
            OutlinedTextField(s.price, { v -> vm.edit { copy(price = v.filter(Char::isDigit).take(10)) } }, label = { Text("Price (₹)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
                isError = s.showErrors && Validators.priceError(s.price) != null)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(s.negotiable, { v -> vm.edit { copy(negotiable = v) } }); Spacer(Modifier.width(8.dp)); Text("Price is negotiable")
            }
            Dropdown("Condition", s.condition.label, Condition.entries, { it.label }, { c -> vm.edit { copy(condition = c) } })
            Dropdown("Locality in Ahmedabad", s.locality, Ahmedabad.localities, { it }, { l -> vm.edit { copy(locality = l) } })
            Text("Photos (${s.existingUrls.size + s.newImages.size}/${Limits.MAX_IMAGES})", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedCard({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.size(90.dp)) {
                        Box(Modifier.fillMaxSize(), Alignment.Center) { Icon(Icons.Filled.AddAPhoto, "Add photos") }
                    }
                }
                items(s.existingUrls) { u -> AsyncImage(u, null, Modifier.size(90.dp), contentScale = ContentScale.Crop) }
                items(s.newImages) { u -> AsyncImage(u, null, Modifier.size(90.dp), contentScale = ContentScale.Crop) }
            }
            s.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button({ vm.submit(onDone) }, enabled = !s.submitting, modifier = Modifier.fillMaxWidth()) {
                if (s.submitting) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text(if (vm.isEdit) "Save changes" else "Post now")
            }
        }
    }
}
