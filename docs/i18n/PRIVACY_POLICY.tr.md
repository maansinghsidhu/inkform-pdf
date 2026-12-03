# InkForm — Gizlilik Politikası

**Son Güncelleme:** 2026-12-02 · **Paket Kimliği:** `io.appfactory.inkform`

> **Diller:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | **Türkçe** | [العربية](PRIVACY_POLICY.ar.md)

## 1. Önce Cihaz Üzerinde Belge İşleme
PDF doldurma, el yazısı imza yakalama, kağıt form perspektif düzeltme, AcroForm ayrıştırma ve cihaz üzerinde OCR alan algılama (`foss` sürümünde Tesseract 5, `play` sürümünde Google ML Kit) **%100 cihazınızda çalışır**. Siz açıkça bir yedek dışa aktarımı veya isteğe bağlı bulut eşitlemesi başlatmadıkça PDF'leriniz, taramalarınız, imzalarınız ve kimlik profilleriniz telefonunuzdan asla çıkmaz.

## 2. Sıfır Reklam ve Sıfır İzleyici
InkForm hiçbir **reklam SDK'sı**, **davranışsal analiz** veya **üçüncü taraf izleme kütüphanesi** içermez. Dışa aktarılan PDF'lere hiçbir zaman tanıtım filigranı veya sayfa sınırı eklenmez.

## 3. Açık Kaynak Çevrimdışı Mod (`foss` Sürümü)
F-Droid, IzzyOnDroid ve GitHub Releases üzerinden dağıtılan açık kaynaklı `foss` derlemesi **hiçbir `INTERNET` izni beyan etmez**. Kimlik profilleri Android Keystore destekli AES-256-GCM ile şifrelenir ve taşınabilir JSON yedekleri yalnızca yerel cihaz depolamasına (`context.filesDir/backups`) yazılır.

## 4. İsteğe Bağlı Bulut Eşitlemesi (`play` Sürümü)
Hesapla oturum açma tamamen isteğe bağlıdır. Google Play sürümünde Google (Credential Manager) veya E-posta/Şifre ile giriş yapmayı seçerseniz kimlik doğrulaması yalıtılmış `inkform-pdf-jpsxt` Firebase Auth kiracısını kullanır ve şifreli yedekler yalnızca yalıtılmış `inkform-pdf` Cloud Firestore veritabanına eşitlenir. İstediğiniz zaman **Ayarlar** üzerinden tek dokunuşla çıkış yapabilir veya iki adımlı yeniden doğrulama ile bulut hesabınızı ve eşitlenen verilerinizi kalıcı olarak silebilirsiniz.

## 5. Yerel Depolama Kontrolü ve Veri Taşınabilirliği
Belgeleriniz ve kimlik kasanız üzerinde her zaman tam kontrole sahipsiniz:
- Doğrudan **Ayarlar** içinden profillerin ve çalışma alanının taşınabilir JSON anlık görüntülerini dışa aktarın.
- Geçici tarama ve oluşturma önbelleklerini tek dokunuşla temizleyin.
- Kaydedilmiş imzaları ve resmi mühürleri Android Biyometri (parmak izi/yüz/cihaz kilidi) ile kilitleyin.
- Yerel veya bulut hesabınızı doğrudan uygulama içinden kalıcı olarak silin.

## 6. Hukuki ve Belge Doğrulama Bildirimi
InkForm; PDF ve kağıt formları doldurmanıza, imzalamanıza, düzleştirmenize (flatten) ve SHA-256 denetim özetleri eklemenize yardımcı olur. Yürürlükteki elektronik imza yasaları kapsamında alıcı tarafça açıkça kabul edilmedikçe, yerel olarak oluşturulan bir elektronik imza veya SHA-256 sağlama toplamı noter onayının veya resmi kriptografik PKI sertifikasyonunun yerini almaz. Göndermeden önce düzleştirilmiş PDF'leri mutlaka kontrol edin.
