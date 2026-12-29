package com.polat.albatros40

/** Manufacturer-specific guidance for keeping user-requested media playback alive. */
internal data class OemGuidance(
    val title: String,
    val summary: String,
    val steps: List<String>
)

internal object OemCompatibility {
    fun guidanceFor(deviceDescription: String): OemGuidance {
        val device = deviceDescription.lowercase()
        return when {
            listOf("xiaomi", "redmi", "poco").any { device.contains(it) } -> OemGuidance(
                title = "Xiaomi / Redmi / POCO arka plan ayarları",
                summary = "MIUI veya HyperOS, uzun süreli arka plan oynatımını pil tasarrufu nedeniyle durdurabilir.",
                steps = listOf(
                    "Ayarlar > Uygulamalar > İzinler > Otomatik başlatma bölümünde Albatros40'a izin ver (menü adı sürüme göre değişebilir).",
                    "Albatros40 > Pil tasarrufu bölümünde Kısıtlama yok / No restrictions seç.",
                    "Son uygulamalar ekranında Albatros40 kartında kilit seçeneği varsa kilitle; temizleme işlemi uygulamayı kapatmasın."
                )
            )
            "samsung" in device -> OemGuidance(
                title = "Samsung One UI arka plan ayarları",
                summary = "One UI, uyuyan veya derin uyuyan uygulamaların arka plan ağ ve oynatma işlemlerini kısıtlayabilir.",
                steps = listOf(
                    "Ayarlar > Pil > Arka plan kullanım sınırları > Asla uyumayan uygulamalar bölümüne Albatros40'ı ekle.",
                    "Albatros40 > Pil bölümünde Kısıtlanmamış / Unrestricted seçeneğini kullan.",
                    "Güç tasarrufu açıkken arka plan veri kısıtlaması uygulanmadığını kontrol et."
                )
            )
            "huawei" in device || "honor" in device -> OemGuidance(
                title = "Huawei / HONOR arka plan ayarları",
                summary = "EMUI ve bazı HarmonyOS sürümlerindeki uygulama başlatma yönetimi, ekran kapandığında oynatmayı durdurabilir.",
                steps = listOf(
                    "Ayarlar > Uygulamalar > Uygulama başlatma bölümünde Albatros40 için Otomatik yönetimi kapatıp Otomatik başlat, İkincil başlatma ve Arka planda çalıştır seçeneklerini aç.",
                    "Pil > Uygulama başlatma veya Pil optimizasyonu bölümünde Albatros40'ın arka planda çalışmasına izin ver.",
                    "Son uygulamalar ekranında uygulamayı kilitleme seçeneği varsa kullan."
                )
            )
            else -> OemGuidance(
                title = "Android arka plan oynatma ayarları",
                summary = "Üreticiye göre pil yönetimi değişebilir. Arka plan oynatımı için Albatros40'ın pil kullanımını kısıtlamayın.",
                steps = listOf(
                    "Ayarlar > Uygulamalar > Albatros40 > Pil bölümünde Kısıtlanmamış seçeneğini tercih et.",
                    "Arka plan veri kullanımına izin ver ve uygulamayı pil tasarrufu kısıtlamalarından çıkar.",
                    "Medya bildirimlerine izin ver."
                )
            )
        }
    }
}
