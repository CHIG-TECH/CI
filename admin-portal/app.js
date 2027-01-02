/* COAP | DA'AWATUL-RUSUL — Standalone Responsive Web Admin Portal
 * Zero-dependency vanilla JS sharing the exact schema ("coap-ecosystem-bundle-v1"),
 * 6-role RBAC permission matrix, salted multi-round SHA-256 auth, one-time recovery
 * code flow, workflow states, and append-only audit logs with the Android app.
 *
 * Security rule: Uses ONLY safe DOM APIs (createElement / textContent / replaceChildren).
 * Never uses innerHTML with dynamic data, never stores plaintext passphrases, and never
 * exports password hashes, salts, or recovery code hashes.
 */
(() => {
  "use strict";

  const STORAGE_KEY = "coap_admin_portal_v1";
  const SCHEMA_VERSION = "coap-ecosystem-bundle-v1";
  const HASH_ROUNDS = 4096;
  const RECOVERY_SALT = "coap_recovery_v1";
  const RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  const MAX_BUNDLE_BYTES = 5_000_000;
  const EMAIL_REGEX = /^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$/;

  const ROLES = [
    { key: "SUPER_ADMIN", label: "Super Administrator" },
    { key: "ADMIN", label: "Administrator" },
    { key: "CONTENT_EDITOR", label: "Content Editor" },
    { key: "REVIEWER", label: "Reviewer & Approver" },
    { key: "DAWAH_COORDINATOR", label: "Da’wah Coordinator" },
    { key: "USER", label: "Standard Learner" },
  ];

  const PERMISSIONS = [
    { key: "MANAGE_ADMINS", label: "Manage administrator accounts & roles" },
    { key: "MANAGE_USERS", label: "Manage learner & member accounts" },
    { key: "MANAGE_CONTENT", label: "Create, edit & delete educational content" },
    { key: "REVIEW_PUBLISH", label: "Review, approve, schedule & publish content" },
    { key: "MANAGE_DAWAH", label: "Manage New Muslims, mentorship & Da’wah reports" },
    { key: "MANAGE_ANNOUNCEMENTS", label: "Publish announcements & notifications" },
    { key: "MANAGE_SETTINGS", label: "Edit app settings, navigation & sync config" },
    { key: "VIEW_AUDIT_LOGS", label: "View security & activity audit logs" },
    { key: "MANAGE_BACKUPS", label: "Export & import ecosystem backup bundles" },
  ];

  const ROLE_PERMISSIONS = {
    SUPER_ADMIN: PERMISSIONS.map((p) => p.key),
    ADMIN: [
      "MANAGE_USERS",
      "MANAGE_CONTENT",
      "REVIEW_PUBLISH",
      "MANAGE_DAWAH",
      "MANAGE_ANNOUNCEMENTS",
      "MANAGE_SETTINGS",
      "VIEW_AUDIT_LOGS",
      "MANAGE_BACKUPS",
    ],
    CONTENT_EDITOR: ["MANAGE_CONTENT"],
    REVIEWER: ["REVIEW_PUBLISH", "MANAGE_ANNOUNCEMENTS", "VIEW_AUDIT_LOGS"],
    DAWAH_COORDINATOR: ["MANAGE_DAWAH", "MANAGE_ANNOUNCEMENTS"],
    USER: [],
  };

  const DOMAINS = [
    { key: "ARTICLE", label: "Articles & Publications" },
    { key: "QURAN", label: "Qur’an Resources" },
    { key: "DUA", label: "Du’a & Dhikr" },
    { key: "DOWNLOAD", label: "Books, PDFs & Downloads" },
    { key: "MEDIA", label: "Audio & Video" },
    { key: "COURSE", label: "Courses, Lessons & Exams" },
    { key: "MENTORSHIP", label: "New Muslims & Mentorship" },
    { key: "DAWAH_REPORT", label: "Da’wah Activities & Reports" },
    { key: "ANNOUNCEMENT", label: "Announcements & Alerts" },
  ];

  const STATUSES = [
    { key: "DRAFT", label: "Draft" },
    { key: "IN_REVIEW", label: "In Review" },
    { key: "APPROVED", label: "Approved" },
    { key: "SCHEDULED", label: "Scheduled" },
    { key: "PUBLISHED", label: "Published" },
    { key: "ARCHIVED", label: "Archived" },
  ];

  const ACCOUNT_STATUSES = [
    { key: "ACTIVE", label: "Active" },
    { key: "SUSPENDED", label: "Suspended" },
  ];

  const I18N_KEY_DEFAULT = "i18n.default_language";
  const I18N_KEY_CUSTOM = "i18n.custom_languages";
  const I18N_OVERRIDE_PREFIX = "i18n.overrides.";

  const BUILTIN_LANGUAGES = [
    { code: "en", displayName: "English", nativeName: "English", isRtl: false, isBuiltIn: true },
    { code: "ny", displayName: "Chichewa", nativeName: "Chichewa", isRtl: false, isBuiltIn: true },
    { code: "ar", displayName: "Arabic", nativeName: "العربية", isRtl: true, isBuiltIn: true },
    { code: "fr", displayName: "French", nativeName: "Français", isRtl: false, isBuiltIn: true },
    { code: "pt", displayName: "Portuguese", nativeName: "Português", isRtl: false, isBuiltIn: true },
    { code: "sw", displayName: "Swahili", nativeName: "Kiswahili", isRtl: false, isBuiltIn: true },
    { code: "ha", displayName: "Hausa", nativeName: "Hausa", isRtl: false, isBuiltIn: true },
    { code: "ur", displayName: "Urdu", nativeName: "اردو", isRtl: true, isBuiltIn: true },
    { code: "id", displayName: "Indonesian", nativeName: "Bahasa Indonesia", isRtl: false, isBuiltIn: true },
    { code: "tr", displayName: "Turkish", nativeName: "Türkçe", isRtl: false, isBuiltIn: true },
  ];

  const TRANSLATIONS = {
    en: {
      "nav.my_account": "My Account", "admin.dashboard": "Dashboard", "admin.content": "Content CMS",
      "admin.users": "Users & RBAC", "admin.languages": "Languages", "admin.settings": "Settings & Sync", "admin.audit": "Audit Logs",
      "auth.login_title": "Login", "auth.create_title": "Create Account", "auth.recover_title": "Recover Access",
      "auth.subtitle": "Create an account or log in — opens according to your role & responsibilities",
      "auth.email": "Email Address", "auth.passphrase": "Passphrase", "auth.sign_in_btn": "Login",
      "auth.logout": "Sign Out", "common.menu": "Menu", "common.light": "Light", "common.dark": "Dark",
      "common.save": "Save", "common.cancel": "Cancel", "common.delete": "Delete", "common.edit": "Edit",
      "admin.add_language": "Add Language", "admin.default_language": "Default App Language",
      "admin.set_default": "Set Default", "admin.publish_translations": "Publish Translation",
      "admin.completeness": "Completeness", "admin.filter_all": "All", "admin.filter_untranslated": "Untranslated",
      "admin.filter_overridden": "Customized",
      "account.responsibilities": "Your Role & Responsibilities", "account.edit_profile": "Edit My Profile",
      "account.save_profile": "Save Profile Changes", "account.department": "Community / Department", "account.notes": "Personal Bio / Notes",
      "role.SUPER_ADMIN": "Super Administrator", "role.ADMIN": "Administrator", "role.CONTENT_EDITOR": "Content Editor",
      "role.REVIEWER": "Reviewer & Approver", "role.DAWAH_COORDINATOR": "Da’wah Coordinator", "role.USER": "Standard Learner",
    },
    ny: {
      "nav.my_account": "Akaunti Yanga", "admin.dashboard": "Chikwangwani", "admin.content": "Zolemba (CMS)",
      "admin.users": "Ogwiritsa & Maudindo", "admin.languages": "Ziyankhulo", "admin.settings": "Zokonda & Sync", "admin.audit": "Zochitika",
      "auth.login_title": "Lowani", "auth.create_title": "Pangani Akaunti", "auth.recover_title": "Bwezerani",
      "auth.subtitle": "Pangani akaunti kapena lowani — imatsegula malinga ndi udindo wanu",
      "auth.email": "Imelo", "auth.passphrase": "Mawu Achinsinsi", "auth.sign_in_btn": "Lowani",
      "auth.logout": "Tulukani", "common.menu": "Menyu", "common.light": "Kuwala", "common.dark": "Mdima",
      "common.save": "Sungani", "common.cancel": "Letsani", "common.delete": "Chotsani", "common.edit": "Sinthani",
      "admin.add_language": "Onjezani Chiyankhulo", "admin.default_language": "Chiyankhulo Chachikulu",
      "admin.set_default": "Ikani Chachikulu", "admin.publish_translations": "Falitsani",
      "admin.completeness": "Kukwanira", "admin.filter_all": "Zonse", "admin.filter_untranslated": "Zosamasuliridwa",
      "admin.filter_overridden": "Zosinthidwa",
      "account.responsibilities": "Udindo ndi Ntchito Zanu", "account.edit_profile": "Sinthani Mbiri Yanga",
      "account.save_profile": "Sungani Zosintha", "account.department": "Gulu / Dipatimenti", "account.notes": "Mbiri / Zolemba",
      "role.SUPER_ADMIN": "Woyang’anira Wamkulu", "role.ADMIN": "Woyang’anira", "role.CONTENT_EDITOR": "Mkonzi wa Zolemba",
      "role.REVIEWER": "Wopenda & Wovomereza", "role.DAWAH_COORDINATOR": "Wotsogolera Da’wah", "role.USER": "Wophunzira",
    },
    ar: {
      "nav.my_account": "حسابي", "admin.dashboard": "لوحة التحكم", "admin.content": "إدارة المحتوى",
      "admin.users": "المستخدمون والصلاحيات", "admin.languages": "اللغات", "admin.settings": "الإعدادات والمزامنة", "admin.audit": "سجل التدقيق",
      "auth.login_title": "تسجيل الدخول", "auth.create_title": "إنشاء حساب", "auth.recover_title": "استعادة الوصول",
      "auth.subtitle": "أنشئ حساباً أو سجل الدخول — يُفتح حسابك وفق دورك ومسؤولياتك",
      "auth.email": "البريد الإلكتروني", "auth.passphrase": "كلمة المرور", "auth.sign_in_btn": "دخول",
      "auth.logout": "تسجيل الخروج", "common.menu": "القائمة", "common.light": "فاتح", "common.dark": "داكن",
      "common.save": "حفظ", "common.cancel": "إلغاء", "common.delete": "حذف", "common.edit": "تعديل",
      "admin.add_language": "إضافة لغة", "admin.default_language": "لغة التطبيق الافتراضية",
      "admin.set_default": "تعيين كافتراضية", "admin.publish_translations": "نشر الترجمة",
      "admin.completeness": "نسبة الاكتمال", "admin.filter_all": "الكل", "admin.filter_untranslated": "غير مترجم",
      "admin.filter_overridden": "مخصص",
      "account.responsibilities": "دورك ومسؤولياتك", "account.edit_profile": "تعديل ملفي الشخصي",
      "account.save_profile": "حفظ التغييرات", "account.department": "المجتمع / القسم", "account.notes": "نبذة شخصية / ملاحظات",
      "role.SUPER_ADMIN": "المدير الأعلى", "role.ADMIN": "مدير", "role.CONTENT_EDITOR": "محرر محتوى",
      "role.REVIEWER": "مراجع ومعتمد", "role.DAWAH_COORDINATOR": "منسق الدعوة", "role.USER": "متعلم",
    },
    fr: {
      "nav.my_account": "Mon compte", "admin.dashboard": "Tableau de bord", "admin.content": "Contenus CMS",
      "admin.users": "Utilisateurs & RBAC", "admin.languages": "Langues", "admin.settings": "Paramètres & Sync", "admin.audit": "Journaux d’audit",
      "auth.login_title": "Connexion", "auth.create_title": "Créer un compte", "auth.recover_title": "Récupérer l’accès",
      "auth.subtitle": "Créez un compte ou connectez-vous selon votre rôle",
      "auth.email": "Adresse e-mail", "auth.passphrase": "Mot de passe", "auth.sign_in_btn": "Connexion",
      "auth.logout": "Déconnexion", "common.menu": "Menu", "common.light": "Clair", "common.dark": "Sombre",
      "common.save": "Enregistrer", "common.cancel": "Annuler", "common.delete": "Supprimer", "common.edit": "Modifier",
      "admin.add_language": "Ajouter une langue", "admin.default_language": "Langue par défaut",
      "admin.set_default": "Définir par défaut", "admin.publish_translations": "Publier",
      "admin.completeness": "Complétude", "admin.filter_all": "Tous", "admin.filter_untranslated": "Non traduit",
      "admin.filter_overridden": "Personnalisé",
      "account.responsibilities": "Votre rôle et responsabilités", "account.edit_profile": "Modifier mon profil",
      "account.save_profile": "Enregistrer le profil", "account.department": "Communauté / Département", "account.notes": "Bio / Notes",
      "role.SUPER_ADMIN": "Super Administrateur", "role.ADMIN": "Administrateur", "role.CONTENT_EDITOR": "Éditeur",
      "role.REVIEWER": "Réviseur", "role.DAWAH_COORDINATOR": "Coordinateur Da’wah", "role.USER": "Apprenant",
    },
    pt: {
      "nav.my_account": "Minha conta", "admin.dashboard": "Painel", "admin.content": "Conteúdo CMS",
      "admin.users": "Utilizadores & RBAC", "admin.languages": "Idiomas", "admin.settings": "Definições & Sync", "admin.audit": "Auditoria",
      "auth.login_title": "Entrar", "auth.create_title": "Criar conta", "auth.recover_title": "Recuperar acesso",
      "auth.subtitle": "Crie uma conta ou entre conforme a sua função",
      "auth.email": "E-mail", "auth.passphrase": "Palavra-passe", "auth.sign_in_btn": "Entrar",
      "auth.logout": "Sair", "common.menu": "Menu", "common.light": "Claro", "common.dark": "Escuro",
      "common.save": "Guardar", "common.cancel": "Cancelar", "common.delete": "Eliminar", "common.edit": "Editar",
      "admin.add_language": "Adicionar idioma", "admin.default_language": "Idioma padrão",
      "admin.set_default": "Definir padrão", "admin.publish_translations": "Publicar",
      "admin.completeness": "Conclusão", "admin.filter_all": "Todos", "admin.filter_untranslated": "Não traduzido",
      "admin.filter_overridden": "Personalizado",
      "account.responsibilities": "Sua função e responsabilidades", "account.edit_profile": "Editar perfil",
      "account.save_profile": "Guardar alterações", "account.department": "Comunidade / Departamento", "account.notes": "Notas / Bio",
      "role.SUPER_ADMIN": "Super Administrador", "role.ADMIN": "Administrador", "role.CONTENT_EDITOR": "Editor",
      "role.REVIEWER": "Revisor", "role.DAWAH_COORDINATOR": "Coordenador Da’wah", "role.USER": "Estudante",
    },
    sw: {
      "nav.my_account": "Akaunti Yangu", "admin.dashboard": "Dashibodi", "admin.content": "Maudhui CMS",
      "admin.users": "Watumiaji & RBAC", "admin.languages": "Lugha", "admin.settings": "Mipangilio & Sync", "admin.audit": "Kumbukumbu",
      "auth.login_title": "Ingia", "auth.create_title": "Fungua Akaunti", "auth.recover_title": "Rejesha",
      "auth.subtitle": "Fungua akaunti au ingia kulingana na wajibu wako",
      "auth.email": "Barua pepe", "auth.passphrase": "Nenosiri", "auth.sign_in_btn": "Ingia",
      "auth.logout": "Toka", "common.menu": "Menyu", "common.light": "Mwanga", "common.dark": "Giza",
      "common.save": "Hifadhi", "common.cancel": "Ghairi", "common.delete": "Futa", "common.edit": "Hariri",
      "admin.add_language": "Ongeza Lugha", "admin.default_language": "Lugha Chaguomsingi",
      "admin.set_default": "Weka Chaguomsingi", "admin.publish_translations": "Chapisha",
      "admin.completeness": "Ukamilifu", "admin.filter_all": "Zote", "admin.filter_untranslated": "Hazijatafsiriwa",
      "admin.filter_overridden": "Zilizobadilishwa",
      "account.responsibilities": "Wajibu na Majukumu Yako", "account.edit_profile": "Hariri Wasifu",
      "account.save_profile": "Hifadhi Mabadiliko", "account.department": "Jumuiya / Idara", "account.notes": "Wasifu / Maelezo",
      "role.SUPER_ADMIN": "Msimamizi Mkuu", "role.ADMIN": "Msimamizi", "role.CONTENT_EDITOR": "Mhariri",
      "role.REVIEWER": "Mkaguzi", "role.DAWAH_COORDINATOR": "Mratibu wa Da’wah", "role.USER": "Mwanafunzi",
    },
    ha: {
      "nav.my_account": "Asusun Na", "admin.dashboard": "Allon Kulawa", "admin.content": "Abubuwa CMS",
      "admin.users": "Masu Amfani", "admin.languages": "Harsuna", "admin.settings": "Saituna & Sync", "admin.audit": "Tarihi",
      "auth.login_title": "Shiga", "auth.create_title": "Ƙirƙiri Asusu", "auth.recover_title": "Dawo da Shiga",
      "auth.subtitle": "Ƙirƙiri asusu ko shiga gwargwadon matsayinka",
      "auth.email": "Imel", "auth.passphrase": "Kalmar Sirri", "auth.sign_in_btn": "Shiga",
      "auth.logout": "Fita", "common.menu": "Menu", "common.light": "Haske", "common.dark": "Duhu",
      "common.save": "Ajiye", "common.cancel": "Soke", "common.delete": "Goge", "common.edit": "Gyara",
      "admin.add_language": "Ƙara Harshe", "admin.default_language": "Harshen Asali",
      "admin.set_default": "Sanya Asali", "admin.publish_translations": "Buga",
      "admin.completeness": "Cika", "admin.filter_all": "Duka", "admin.filter_untranslated": "Ba a fassara ba",
      "admin.filter_overridden": "An gyara",
      "account.responsibilities": "Matsayi da Ayyukanka", "account.edit_profile": "Gyara Bayani",
      "account.save_profile": "Ajiye Canje-canje", "account.department": "Al’umma / Sashe", "account.notes": "Tarihi / Bayani",
      "role.SUPER_ADMIN": "Babban Mai Gudanarwa", "role.ADMIN": "Mai Gudanarwa", "role.CONTENT_EDITOR": "Editan Abubuwa",
      "role.REVIEWER": "Mai Duba", "role.DAWAH_COORDINATOR": "Mai Gudanar da Da’wah", "role.USER": "Ɗalibi",
    },
    ur: {
      "nav.my_account": "میرا اکاؤنٹ", "admin.dashboard": "ڈیش بورڈ", "admin.content": "مواد کی ترتیب",
      "admin.users": "صارفین اور اختیارات", "admin.languages": "زبانیں", "admin.settings": "ترتیبات اور ہم آہنگی", "admin.audit": "آڈٹ لاگز",
      "auth.login_title": "لاگ ان", "auth.create_title": "اکاؤنٹ بنائیں", "auth.recover_title": "رسائی بحال کریں",
      "auth.subtitle": "اکاؤنٹ بنائیں یا لاگ ان کریں — آپ کے کردار کے مطابق کھلے گا",
      "auth.email": "ای میل", "auth.passphrase": "پاس فریز", "auth.sign_in_btn": "لاگ ان",
      "auth.logout": "سائن آؤٹ", "common.menu": "مینو", "common.light": "روشن", "common.dark": "تاریک",
      "common.save": "محفوظ کریں", "common.cancel": "منسوخ", "common.delete": "حذف کریں", "common.edit": "ترمیم",
      "admin.add_language": "زبان شامل کریں", "admin.default_language": "بنیادی زبان",
      "admin.set_default": "بنیادی مقرر کریں", "admin.publish_translations": "ترجمہ شائع کریں",
      "admin.completeness": "مکمل ہونے کی شرح", "admin.filter_all": "سب", "admin.filter_untranslated": "غیر ترجمہ شدہ",
      "admin.filter_overridden": "تبدیل شدہ",
      "account.responsibilities": "آپ کا کردار اور ذمہ داریاں", "account.edit_profile": "پروفائل میں ترمیم",
      "account.save_profile": "تبدیلیاں محفوظ کریں", "account.department": "کمیونٹی / شعبہ", "account.notes": "تعارف / نوٹس",
      "role.SUPER_ADMIN": "سپر ایڈمنسٹریٹر", "role.ADMIN": "ایڈمنسٹریٹر", "role.CONTENT_EDITOR": "ایڈیٹر",
      "role.REVIEWER": "جائزہ نگار", "role.DAWAH_COORDINATOR": "کوآرڈینیٹر دعوت", "role.USER": "طالب علم",
    },
    id: {
      "nav.my_account": "Akun Saya", "admin.dashboard": "Dasbor", "admin.content": "Konten CMS",
      "admin.users": "Pengguna & RBAC", "admin.languages": "Bahasa", "admin.settings": "Pengaturan & Sync", "admin.audit": "Log Audit",
      "auth.login_title": "Masuk", "auth.create_title": "Buat Akun", "auth.recover_title": "Pulihkan Akses",
      "auth.subtitle": "Buat akun atau masuk sesuai peran dan tanggung jawab Anda",
      "auth.email": "Email", "auth.passphrase": "Kata Sandi", "auth.sign_in_btn": "Masuk",
      "auth.logout": "Keluar", "common.menu": "Menu", "common.light": "Terang", "common.dark": "Gelap",
      "common.save": "Simpan", "common.cancel": "Batal", "common.delete": "Hapus", "common.edit": "Ubah",
      "admin.add_language": "Tambah Bahasa", "admin.default_language": "Bahasa Default",
      "admin.set_default": "Jadikan Default", "admin.publish_translations": "Terbitkan",
      "admin.completeness": "Kelengkapan", "admin.filter_all": "Semua", "admin.filter_untranslated": "Belum diterjemahkan",
      "admin.filter_overridden": "Dikustomisasi",
      "account.responsibilities": "Peran & Tanggung Jawab Anda", "account.edit_profile": "Ubah Profil",
      "account.save_profile": "Simpan Perubahan", "account.department": "Komunitas / Bagian", "account.notes": "Bio / Catatan",
      "role.SUPER_ADMIN": "Super Administrator", "role.ADMIN": "Administrator", "role.CONTENT_EDITOR": "Editor",
      "role.REVIEWER": "Peninjau", "role.DAWAH_COORDINATOR": "Koordinator Dakwah", "role.USER": "Pelajar",
    },
    tr: {
      "nav.my_account": "Hesabım", "admin.dashboard": "Kontrol Paneli", "admin.content": "İçerik CMS",
      "admin.users": "Kullanıcılar & RBAC", "admin.languages": "Diller", "admin.settings": "Ayarlar & Sync", "admin.audit": "Denetim Kayıtları",
      "auth.login_title": "Giriş", "auth.create_title": "Hesap Oluştur", "auth.recover_title": "Erişimi Kurtar",
      "auth.subtitle": "Hesap oluşturun veya rolünüze göre giriş yapın",
      "auth.email": "E-posta", "auth.passphrase": "Parola", "auth.sign_in_btn": "Giriş",
      "auth.logout": "Çıkış", "common.menu": "Menü", "common.light": "Açık", "common.dark": "Koyu",
      "common.save": "Kaydet", "common.cancel": "İptal", "common.delete": "Sil", "common.edit": "Düzenle",
      "admin.add_language": "Dil Ekle", "admin.default_language": "Varsayılan Dil",
      "admin.set_default": "Varsayılan Yap", "admin.publish_translations": "Yayınla",
      "admin.completeness": "Tamamlanma", "admin.filter_all": "Tümü", "admin.filter_untranslated": "Çevrilmemiş",
      "admin.filter_overridden": "Özelleştirilmiş",
      "account.responsibilities": "Rol ve Sorumluluklarınız", "account.edit_profile": "Profili Düzenle",
      "account.save_profile": "Değişiklikleri Kaydet", "account.department": "Topluluk / Bölüm", "account.notes": "Notlar / Biyo",
      "role.SUPER_ADMIN": "Süper Yönetici", "role.ADMIN": "Yönetici", "role.CONTENT_EDITOR": "İçerik Editörü",
      "role.REVIEWER": "İnceleyici", "role.DAWAH_COORDINATOR": "Da’wah Koordinatörü", "role.USER": "Öğrenci",
    },
  };

  function getSettingVal(key, fallback = "") {
    const found = (state.settings || []).find((s) => s.key === key);
    return found && typeof found.value === "string" ? found.value : fallback;
  }

  function upsertSettingRaw(key, value, category, label, description) {
    const now = Date.now();
    const actor = session ? session.email : "system";
    const existing = state.settings.find((s) => s.key === key);
    if (existing) {
      existing.value = value;
      existing.updatedBy = actor;
      existing.updatedAt = now;
    } else {
      state.settings.push({ key, value, category, label, description, updatedBy: actor, updatedAt: now });
    }
    persistState();
  }

  function getAllLanguages() {
    let custom = [];
    try {
      const parsed = JSON.parse(getSettingVal(I18N_KEY_CUSTOM, "[]"));
      if (Array.isArray(parsed)) {
        custom = parsed
          .filter((l) => l && l.code && l.displayName && !BUILTIN_LANGUAGES.some((b) => b.code === String(l.code).toLowerCase()))
          .map((l) => ({
            code: String(l.code).toLowerCase(),
            displayName: String(l.displayName),
            nativeName: String(l.nativeName || l.displayName),
            isRtl: Boolean(l.isRtl),
            isBuiltIn: false,
          }));
      }
    } catch { custom = []; }
    return [...BUILTIN_LANGUAGES, ...custom];
  }

  function getOverrides(code) {
    try {
      const parsed = JSON.parse(getSettingVal(I18N_OVERRIDE_PREFIX + String(code).toLowerCase(), "{}"));
      return parsed && typeof parsed === "object" ? parsed : {};
    } catch { return {}; }
  }

  function getActiveLangCode() {
    const langs = getAllLanguages();
    const preferred = state.language || getSettingVal(I18N_KEY_DEFAULT, "en") || "en";
    return langs.some((l) => l.code === preferred) ? preferred : "en";
  }

  function getActiveLang() {
    const code = getActiveLangCode();
    return getAllLanguages().find((l) => l.code === code) || BUILTIN_LANGUAGES[0];
  }

  function t(key) {
    const code = getActiveLangCode();
    const ov = getOverrides(code);
    const enOv = getOverrides("en");
    return (
      (ov[key] && String(ov[key]).trim()) ||
      (TRANSLATIONS[code] && TRANSLATIONS[code][key]) ||
      (enOv[key] && String(enOv[key]).trim()) ||
      (TRANSLATIONS.en && TRANSLATIONS.en[key]) ||
      key
    );
  }

  function langCompleteness(code) {
    const keys = Object.keys(TRANSLATIONS.en);
    const ov = getOverrides(code);
    const pack = TRANSLATIONS[code] || {};
    const done = keys.filter((k) => (ov[k] && String(ov[k]).trim()) || (pack[k] && String(pack[k]).trim())).length;
    return Math.round((done * 100) / Math.max(keys.length, 1));
  }

  function setLanguageCode(code) {
    state.language = String(code).toLowerCase();
    persistState();
    applyTheme();
    render();
  }

  function buildLanguageSelect(onChange) {
    const active = getActiveLangCode();
    const sel = el("select", { className: "lang-select", "aria-label": "Language" },
      getAllLanguages().map((lang) => {
        const opt = el("option", {
          value: lang.code,
          text: `${lang.nativeName}${lang.isRtl ? " · RTL" : ""}`,
        });
        if (lang.code === active) opt.selected = true;
        return opt;
      })
    );
    sel.addEventListener("change", (ev) => onChange(ev.target.value));
    return sel;
  }

  const TABS = [
    { key: "account", labelKey: "nav.my_account", label: "My Account" },
    { key: "dashboard", labelKey: "admin.dashboard", label: "Dashboard" },
    { key: "content", labelKey: "admin.content", label: "Content CMS" },
    { key: "users", labelKey: "admin.users", label: "Users & RBAC" },
    { key: "languages", labelKey: "admin.languages", label: "Languages" },
    { key: "settings", labelKey: "admin.settings", label: "Settings & Sync" },
    { key: "audit", labelKey: "admin.audit", label: "Audit Logs" },
  ];

  function allowedTabsForRole(roleKey) {
    switch (roleKey) {
      case "USER":
        return TABS.filter((t) => t.key === "account");
      case "CONTENT_EDITOR":
      case "DAWAH_COORDINATOR":
        return [
          TABS.find((t) => t.key === "content"),
          TABS.find((t) => t.key === "dashboard"),
          TABS.find((t) => t.key === "account"),
        ];
      case "REVIEWER":
        return [
          TABS.find((t) => t.key === "content"),
          TABS.find((t) => t.key === "languages"),
          TABS.find((t) => t.key === "dashboard"),
          TABS.find((t) => t.key === "audit"),
          TABS.find((t) => t.key === "account"),
        ];
      default:
        return [
          TABS.find((t) => t.key === "dashboard"),
          TABS.find((t) => t.key === "content"),
          TABS.find((t) => t.key === "users"),
          TABS.find((t) => t.key === "languages"),
          TABS.find((t) => t.key === "settings"),
          TABS.find((t) => t.key === "audit"),
          TABS.find((t) => t.key === "account"),
        ];
    }
  }

  function roleResponsibilities(roleKey) {
    switch (roleKey) {
      case "SUPER_ADMIN":
        return [
          "Full control over administrator accounts, roles, and permissions",
          "Approve, schedule, publish, archive, and delete all content",
          "Manage global settings, backups, and security audit logs",
        ];
      case "ADMIN":
        return [
          "Manage learner, editor, reviewer, and coordinator accounts",
          "Review, publish, schedule, and organize ecosystem content",
          "Configure app settings, backups, and review audit logs",
        ];
      case "CONTENT_EDITOR":
        return [
          "Create and edit articles, Qur’an guides, Du’a, courses, and downloads",
          "Submit completed drafts into the Review Queue for approval",
          "Track publication status across your content studio",
        ];
      case "REVIEWER":
        return [
          "Review submitted content for accuracy and source attribution",
          "Approve, schedule, publish, or archive reviewed items",
          "Post announcements and inspect activity audit logs",
        ];
      case "DAWAH_COORDINATOR":
        return [
          "Manage New Muslim mentorship records and follow-ups",
          "Publish Da’wah activity reports and community announcements",
          "Coordinate outreach updates for offline & online learners",
        ];
      default:
        return [
          "Track personal ATAW-HID learning journey and offline resources",
          "Maintain your personal account profile securely",
          "Receive approved announcements from COAP administration",
        ];
    }
  }

  function applyRoleLanding(roleKey) {
    const allowed = allowedTabsForRole(roleKey);
    ui.activeTab = allowed[0].key;
    if (roleKey === "DAWAH_COORDINATOR") ui.contentDomain = "MENTORSHIP";
    else ui.contentDomain = "ALL";
  }

  // Genuine COAP defaults only — zero fake user accounts, stats, or passwords.
  function createSeedState() {
    const now = Date.now();
    return {
      theme: "light",
      users: [],
      settings: [
        {
          key: "org.motto",
          value: "REVIVING AND SHARING THE TRUTH",
          category: "Identity",
          label: "Organisation Motto",
          description: "Displayed in the Home header, footer, and portal sidebar.",
          updatedBy: "system",
          updatedAt: now,
        },
        {
          key: "org.email",
          value: "coapdaawatulrusul@gmail.com",
          category: "Identity",
          label: "Official Contact Email",
          description: "Primary support and Da’wah inquiry email address.",
          updatedBy: "system",
          updatedAt: now,
        },
        {
          key: "org.whatsapp",
          value: "+265 999 000 000",
          category: "Identity",
          label: "WhatsApp Number",
          description: "Community & New Muslim inquiry line.",
          updatedBy: "system",
          updatedAt: now,
        },
        {
          key: "feature.ai_enabled",
          value: "true",
          category: "Features",
          label: "Enable COAP AI Assistant",
          description: "Shows or pauses access to the online AI learning companion.",
          updatedBy: "system",
          updatedAt: now,
        },
        {
          key: "feature.downloads_enabled",
          value: "true",
          category: "Features",
          label: "Enable Download Centre",
          description: "Controls offline starter pack and book downloads.",
          updatedBy: "system",
          updatedAt: now,
        },
        {
          key: "feature.mentorship_enabled",
          value: "true",
          category: "Features",
          label: "Enable New Muslim Mentorship",
          description: "Enables mentorship tracking in the Admin Panel.",
          updatedBy: "system",
          updatedAt: now,
        },
        {
          key: "system.maintenance_mode",
          value: "false",
          category: "System",
          label: "Maintenance Banner Mode",
          description: "Displays a friendly notice banner on the Home screen.",
          updatedBy: "system",
          updatedAt: now,
        },
        {
          key: "system.maintenance_message",
          value: "",
          category: "System",
          label: "Maintenance Notice Message",
          description: "Optional message displayed when Maintenance Mode is enabled.",
          updatedBy: "system",
          updatedAt: now,
        },
        {
          key: "sync.endpoint_url",
          value: "",
          category: "Sync",
          label: "Custom HTTPS Sync Endpoint (Optional)",
          description: "Optional remote JSON endpoint to sync with the Android app.",
          updatedBy: "system",
          updatedAt: now,
        },
        {
          key: "backup.last_export_at",
          value: "0",
          category: "Backup",
          label: "Last Backup Export Timestamp",
          description: "Unix epoch milliseconds of the most recent JSON backup export.",
          updatedBy: "system",
          updatedAt: now,
        },
      ],
      content: [
        {
          id: "seed_welcome_announcement",
          domain: "ANNOUNCEMENT",
          title: "Offline-First Learning & Admin Portal Ready",
          subtitle: "Official COAP Ecosystem Update",
          body: "Essential starter guides, short Surahs, Daily Du’a, and ATAW-HID lessons are available offline. Administrators can manage content, workflows, settings, and backups directly from the Admin Control Panel.",
          arabicText: "",
          sourceEdition: "COAP Administration — Zomba, Malawi",
          language: "EN",
          mediaUrl: "",
          category: "System",
          status: "PUBLISHED",
          scheduledAt: null,
          publishedAt: now,
          authorEmail: "coapdaawatulrusul@gmail.com",
          reviewerEmail: "coapdaawatulrusul@gmail.com",
          isFeatured: true,
          isOfflineApproved: true,
          sortOrder: 1,
          createdAt: now,
          updatedAt: now,
        },
        {
          id: "seed_media_youtube",
          domain: "MEDIA",
          title: "COAP Official YouTube Channel",
          subtitle: "Video Lectures, Da’wah & Islamic Reminders",
          body: "Official COAP video channel featuring educational talks, ATAW-HID lessons, and Da’wah outreach updates.",
          arabicText: "",
          sourceEdition: "Official COAP Channel",
          language: "EN",
          mediaUrl: "https://www.youtube.com/@coapdaawatulrusul",
          category: "Video",
          status: "PUBLISHED",
          scheduledAt: null,
          publishedAt: now,
          authorEmail: "coapdaawatulrusul@gmail.com",
          reviewerEmail: "coapdaawatulrusul@gmail.com",
          isFeatured: true,
          isOfflineApproved: false,
          sortOrder: 1,
          createdAt: now,
          updatedAt: now,
        },
      ],
      auditLogs: [],
    };
  }

  let state = loadState();
  let session = null; // In-memory only (cleared on reload/sign-out)
  let ui = {
    activeTab: "dashboard",
    authMode: "signin", // signin | recover
    sidebarOpen: false,
    contentSearch: "",
    contentDomain: "ALL",
    contentStatus: "ALL",
    userSearch: "",
    userRoleFilter: "ALL",
    auditFilter: "ALL",
    langEditCode: "en",
    langSearch: "",
    langFilter: "ALL",
    syncBusy: false,
  };

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return createSeedState();
      const parsed = JSON.parse(raw);
      const seed = createSeedState();
      return {
        theme: parsed.theme === "dark" ? "dark" : "light",
        language: typeof parsed.language === "string" ? parsed.language.toLowerCase() : "en",
        users: Array.isArray(parsed.users) ? parsed.users : [],
        settings: Array.isArray(parsed.settings) && parsed.settings.length > 0 ? parsed.settings : seed.settings,
        content: Array.isArray(parsed.content) ? parsed.content : seed.content,
        auditLogs: Array.isArray(parsed.auditLogs) ? parsed.auditLogs : [],
      };
    } catch {
      return createSeedState();
    }
  }

  function persistState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      toast("Browser storage quota reached — export a backup bundle now.", true);
    }
  }

  // --- Crypto & Security Helpers ---
  function isCryptoAvailable() {
    return typeof window !== "undefined" && Boolean(window.crypto && window.crypto.subtle);
  }

  function bytesToHex(bytes) {
    return Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
  }

  function generateSaltHex() {
    const arr = new Uint8Array(16);
    window.crypto.getRandomValues(arr);
    return bytesToHex(arr);
  }

  function generateId(prefix) {
    const arr = new Uint8Array(6);
    window.crypto.getRandomValues(arr);
    return `${prefix}_${bytesToHex(arr)}`;
  }

  async function sha256Text(text) {
    const data = new TextEncoder().encode(text);
    const buf = await window.crypto.subtle.digest("SHA-256", data);
    return bytesToHex(new Uint8Array(buf));
  }

  async function hashSecret(secret, saltHex) {
    const enc = new TextEncoder();
    let current = enc.encode(`${saltHex}:${secret}`);
    for (let i = 0; i < HASH_ROUNDS; i += 1) {
      const digest = await window.crypto.subtle.digest("SHA-256", current);
      current = new Uint8Array(digest);
    }
    return bytesToHex(current);
  }

  function constantTimeEquals(a, b) {
    if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) return false;
    let diff = 0;
    for (let i = 0; i < a.length; i += 1) {
      diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
    }
    return diff === 0;
  }

  async function verifySecret(secret, saltHex, expectedHashHex) {
    if (!secret || !saltHex || !expectedHashHex) return false;
    const actual = await hashSecret(secret, saltHex);
    return constantTimeEquals(actual, expectedHashHex);
  }

  function generateRecoveryCode() {
    const chunk = () => {
      const bytes = new Uint8Array(4);
      window.crypto.getRandomValues(bytes);
      return Array.from(bytes, (b) => RECOVERY_ALPHABET[b % RECOVERY_ALPHABET.length]).join("");
    };
    return `COAP-${chunk()}-${chunk()}-${chunk()}`;
  }

  function normalizeRecoveryCode(raw) {
    return String(raw || "").trim().toUpperCase().replace(/\s+/g, "");
  }

  async function hashRecoveryCode(code) {
    return hashSecret(normalizeRecoveryCode(code), RECOVERY_SALT);
  }

  async function verifyRecoveryCode(input, expectedHash) {
    if (!input || !expectedHash) return false;
    const actual = await hashRecoveryCode(input);
    return constantTimeEquals(actual, expectedHash);
  }

  function normalizeEmail(raw) {
    return String(raw || "").trim().toLowerCase();
  }

  function isValidEmail(raw) {
    return EMAIL_REGEX.test(normalizeEmail(raw));
  }

  function isSafeExternalUrl(raw) {
    const trimmed = String(raw || "").trim();
    if (!trimmed) return true;
    try {
      const u = new URL(trimmed);
      return (u.protocol === "https:" || u.protocol === "http:") && Boolean(u.hostname);
    } catch {
      return false;
    }
  }

  function sanitizeText(raw, maxLen) {
    return String(raw || "").trim().slice(0, maxLen);
  }

  // --- RBAC Helpers ---
  function hasPermission(roleKey, permKey) {
    return (ROLE_PERMISSIONS[roleKey] || []).includes(permKey);
  }

  function canAccessPanel(roleKey) {
    return roleKey !== "USER";
  }

  function assignableRoles(actorRole) {
    if (actorRole === "SUPER_ADMIN") return ROLES;
    if (actorRole === "ADMIN") {
      return ROLES.filter((r) =>
        ["CONTENT_EDITOR", "REVIEWER", "DAWAH_COORDINATOR", "USER"].includes(r.key)
      );
    }
    return [];
  }

  function canManageContentDomain(roleKey, domainKey) {
    if (roleKey === "SUPER_ADMIN" || roleKey === "ADMIN") return true;
    if (roleKey === "CONTENT_EDITOR") {
      return domainKey !== "MENTORSHIP" && domainKey !== "DAWAH_REPORT";
    }
    if (roleKey === "DAWAH_COORDINATOR") {
      return ["MENTORSHIP", "DAWAH_REPORT", "ANNOUNCEMENT"].includes(domainKey);
    }
    return false;
  }

  function roleLabel(roleKey) {
    const translated = t("role." + roleKey);
    if (translated !== "role." + roleKey) return translated;
    return (ROLES.find((r) => r.key === roleKey) || { label: roleKey }).label;
  }

  function domainLabel(domainKey) {
    return (DOMAINS.find((d) => d.key === domainKey) || { label: domainKey }).label;
  }

  function statusLabel(statusKey) {
    return (STATUSES.find((s) => s.key === statusKey) || { label: statusKey }).label;
  }

  function countActiveSuperAdmins() {
    return state.users.filter((u) => u.role === "SUPER_ADMIN" && u.status === "ACTIVE").length;
  }

  function logAudit(actorEmail, actorRole, action, entityType, entityId, summary) {
    state.auditLogs.unshift({
      id: Date.now() + Math.floor(Math.random() * 1000),
      actorEmail: actorEmail || "unknown",
      actorRole: actorRole || "UNKNOWN",
      action,
      entityType,
      entityId: String(entityId || ""),
      summary: sanitizeText(summary, 500),
      timestamp: Date.now(),
    });
    if (state.auditLogs.length > 500) {
      state.auditLogs = state.auditLogs.slice(0, 500);
    }
    persistState();
  }

  function formatDateTime(ts) {
    if (!ts || Number(ts) <= 0) return "Never";
    try {
      return new Date(Number(ts)).toLocaleString(undefined, {
        dateStyle: "medium",
        timeStyle: "short",
      });
    } catch {
      return String(ts);
    }
  }

  // --- Safe DOM Builder Helpers ---
  function el(tag, attrs, children) {
    const node = document.createElement(tag);
    if (attrs) {
      for (const [key, val] of Object.entries(attrs)) {
        if (val === undefined || val === null || val === false) continue;
        if (key === "className") {
          node.className = val;
        } else if (key === "text") {
          node.textContent = String(val);
        } else if (key === "checked") {
          node.checked = Boolean(val);
        } else if (key === "disabled") {
          node.disabled = Boolean(val);
        } else if (key.startsWith("on") && typeof val === "function") {
          node.addEventListener(key.slice(2).toLowerCase(), val);
        } else {
          node.setAttribute(key, String(val));
        }
      }
    }
    if (children !== undefined) {
      const arr = Array.isArray(children) ? children : [children];
      for (const child of arr) {
        if (child === null || child === undefined || child === false) continue;
        node.appendChild(
          typeof child === "string" || typeof child === "number"
            ? document.createTextNode(String(child))
            : child
        );
      }
    }
    return node;
  }

  function toast(message, isError = false) {
    const root = document.getElementById("toast-root");
    if (!root) return;
    const item = el("div", {
      className: `toast${isError ? " err" : ""}`,
      role: "status",
      text: message,
    });
    root.replaceChildren(item);
    window.clearTimeout(toast._timer);
    toast._timer = window.setTimeout(() => {
      if (item.parentNode === root) root.removeChild(item);
    }, 4200);
  }

  function closeModal() {
    const root = document.getElementById("modal-root");
    if (root) root.replaceChildren();
  }

  function openModal(title, bodyNodes, footerButtons) {
    const root = document.getElementById("modal-root");
    if (!root) return;
    const modal = el("div", { className: "modal", role: "dialog", "aria-modal": "true" }, [
      el("div", { className: "row-between", style: "margin-bottom: 14px;" }, [
        el("h2", { style: "margin:0; font-size:18px;", text: title }),
        el("button", { className: "btn sm", type: "button", text: "Close", onClick: closeModal }),
      ]),
      el("div", {}, bodyNodes),
      footerButtons && footerButtons.length
        ? el(
            "div",
            {
              className: "pill-row",
              style: "margin-top:16px; justify-content:flex-end;",
            },
            footerButtons
          )
        : null,
    ]);
    const backdrop = el(
      "div",
      {
        className: "modal-backdrop",
        onClick: (ev) => {
          if (ev.target === backdrop) closeModal();
        },
      },
      [modal]
    );
    root.replaceChildren(backdrop);
  }

  function applyTheme() {
    document.documentElement.setAttribute("data-theme", state.theme);
    const active = getActiveLang();
    document.documentElement.setAttribute("lang", active.code);
    document.documentElement.setAttribute("dir", active.isRtl ? "rtl" : "ltr");
  }

  function toggleTheme() {
    state.theme = state.theme === "dark" ? "light" : "dark";
    persistState();
    applyTheme();
    render();
  }

  // --- Bundle Export / Import ---
  async function buildExportBundleJson() {
    const payload = {
      content: state.content.map((c) => ({
        id: c.id,
        domain: c.domain,
        title: c.title,
        subtitle: c.subtitle || "",
        body: c.body || "",
        arabicText: c.arabicText || "",
        sourceEdition: c.sourceEdition || "",
        language: c.language || "EN",
        mediaUrl: c.mediaUrl || "",
        category: c.category || "General",
        status: c.status || "DRAFT",
        ...(c.scheduledAt != null ? { scheduledAt: c.scheduledAt } : {}),
        ...(c.publishedAt != null ? { publishedAt: c.publishedAt } : {}),
        authorEmail: c.authorEmail || "",
        reviewerEmail: c.reviewerEmail || "",
        isFeatured: Boolean(c.isFeatured),
        isOfflineApproved: Boolean(c.isOfflineApproved),
        sortOrder: Number(c.sortOrder || 0),
        createdAt: Number(c.createdAt || Date.now()),
        updatedAt: Number(c.updatedAt || Date.now()),
      })),
      settings: state.settings.map((s) => ({
        key: s.key,
        value: String(s.value ?? ""),
        category: s.category || "General",
        label: s.label || s.key,
        description: s.description || "",
        updatedBy: s.updatedBy || "",
        updatedAt: Number(s.updatedAt || Date.now()),
      })),
      // Security: Never include passwordHash, passwordSalt, or recoveryCodeHash
      users: state.users.map((u) => ({
        id: u.id,
        fullName: u.fullName,
        email: u.email,
        role: u.role,
        status: u.status,
        department: u.department || "General",
        notes: u.notes || "",
        createdAt: Number(u.createdAt || Date.now()),
        updatedAt: Number(u.updatedAt || Date.now()),
      })),
      auditLogs: state.auditLogs.slice(0, 200).map((log) => ({
        actorEmail: log.actorEmail,
        actorRole: log.actorRole,
        action: log.action,
        entityType: log.entityType,
        entityId: log.entityId,
        summary: log.summary,
        timestamp: Number(log.timestamp || Date.now()),
      })),
    };
    const checksum = isCryptoAvailable()
      ? await sha256Text(JSON.stringify(payload))
      : "";
    return JSON.stringify(
      {
        schema: SCHEMA_VERSION,
        sourcePlatform: "web",
        exportedAt: Date.now(),
        checksumSha256: checksum,
        data: payload,
      },
      null,
      2
    );
  }

  function applyImportedBundle(rawJson) {
    if (typeof rawJson !== "string" || rawJson.length > MAX_BUNDLE_BYTES) {
      throw new Error("Backup bundle exceeds safe size limit (5 MB).");
    }
    const root = JSON.parse(rawJson);
    if (root.schema !== SCHEMA_VERSION) {
      throw new Error(`Unsupported bundle schema '${root.schema}'. Expected '${SCHEMA_VERSION}'.`);
    }
    const data = root.data;
    if (!data || typeof data !== "object") {
      throw new Error("Missing 'data' object in bundle.");
    }
    const now = Date.now();
    const contentArr = Array.isArray(data.content) ? data.content : [];
    const settingsArr = Array.isArray(data.settings) ? data.settings : [];
    const usersArr = Array.isArray(data.users) ? data.users : [];

    // Validate all URLs before mutating state
    for (const c of contentArr) {
      if (!c || !c.id || !c.title) continue;
      if (!isSafeExternalUrl(c.mediaUrl || "")) {
        throw new Error(`Rejected unsafe URL in item '${c.title}'.`);
      }
    }
    for (const s of settingsArr) {
      if (s && s.key === "sync.endpoint_url" && !isSafeExternalUrl(s.value || "")) {
        throw new Error("Rejected unsafe sync endpoint URL.");
      }
    }

    let contentCount = 0;
    for (const obj of contentArr) {
      const id = sanitizeText(obj.id, 128);
      const title = sanitizeText(obj.title, 200);
      if (!id || !title) continue;
      const item = {
        id,
        domain: DOMAINS.some((d) => d.key === obj.domain) ? obj.domain : "ARTICLE",
        title,
        subtitle: sanitizeText(obj.subtitle, 240),
        body: sanitizeText(obj.body, 40_000),
        arabicText: sanitizeText(obj.arabicText, 12_000),
        sourceEdition: sanitizeText(obj.sourceEdition, 240),
        language: sanitizeText(obj.language || "EN", 10),
        mediaUrl: String(obj.mediaUrl || "").trim(),
        category: sanitizeText(obj.category || "General", 80),
        status: STATUSES.some((s) => s.key === obj.status) ? obj.status : "DRAFT",
        scheduledAt: obj.scheduledAt != null ? Number(obj.scheduledAt) : null,
        publishedAt: obj.publishedAt != null ? Number(obj.publishedAt) : null,
        authorEmail: normalizeEmail(obj.authorEmail),
        reviewerEmail: normalizeEmail(obj.reviewerEmail),
        isFeatured: Boolean(obj.isFeatured),
        isOfflineApproved: Boolean(obj.isOfflineApproved),
        sortOrder: Number(obj.sortOrder || 0),
        createdAt: Number(obj.createdAt || now),
        updatedAt: Number(obj.updatedAt || now),
      };
      const idx = state.content.findIndex((x) => x.id === id);
      if (idx >= 0) state.content[idx] = item;
      else state.content.push(item);
      contentCount += 1;
    }

    let settingsCount = 0;
    for (const obj of settingsArr) {
      const key = sanitizeText(obj.key, 100);
      if (!key) continue;
      const setting = {
        key,
        value: sanitizeText(obj.value, 2_000),
        category: sanitizeText(obj.category || "General", 60),
        label: sanitizeText(obj.label || key, 120),
        description: sanitizeText(obj.description, 240),
        updatedBy: normalizeEmail(obj.updatedBy),
        updatedAt: Number(obj.updatedAt || now),
      };
      const idx = state.settings.findIndex((x) => x.key === key);
      if (idx >= 0) state.settings[idx] = setting;
      else state.settings.push(setting);
      settingsCount += 1;
    }

    // Merge non-credential user metadata safely without wiping hashes or demoting Super Admin
    let userCount = 0;
    for (const obj of usersArr) {
      const id = sanitizeText(obj.id, 128);
      const email = normalizeEmail(obj.email);
      if (!id || !isValidEmail(email)) continue;
      const idx = state.users.findIndex((u) => u.id === id || u.email === email);
      if (idx >= 0) {
        state.users[idx] = {
          ...state.users[idx],
          fullName: sanitizeText(obj.fullName || email, 120),
          department: sanitizeText(obj.department || "General", 80),
          notes: sanitizeText(obj.notes, 1_000),
          updatedAt: Number(obj.updatedAt || now),
        };
        userCount += 1;
      } else if (obj.role !== "SUPER_ADMIN") {
        state.users.push({
          id,
          fullName: sanitizeText(obj.fullName || email, 120),
          email,
          role: ROLES.some((r) => r.key === obj.role) ? obj.role : "USER",
          status: ACCOUNT_STATUSES.some((s) => s.key === obj.status) ? obj.status : "ACTIVE",
          department: sanitizeText(obj.department || "General", 80),
          notes: sanitizeText(obj.notes, 1_000),
          passwordSalt: "",
          passwordHash: "",
          recoveryCodeHash: "",
          createdAt: Number(obj.createdAt || now),
          updatedAt: Number(obj.updatedAt || now),
          lastLoginAt: null,
        });
        userCount += 1;
      }
    }

    const summary = `Imported ${contentCount} content items, ${settingsCount} settings, ${userCount} user records from ${root.sourcePlatform || "unknown"}.`;
    if (session) {
      logAudit(session.email, session.role, "BACKUP_IMPORT", "backup", "bundle_v1", summary);
    } else {
      persistState();
    }
    return summary;
  }

  function showRecoveryCodeOnce(code) {
    openModal(
      "Save Your One-Time Recovery Code",
      [
        el("p", {
          style: "margin-top:0; font-size:13px;",
          text: "Store this code safely offline. It is shown only once and only its salted hash is stored in browser storage.",
        }),
        el("div", {
          className: "notice warn",
          style: "font-family: ui-monospace, monospace; font-size:18px; font-weight:700; text-align:center; letter-spacing:0.06em;",
          text: code,
        }),
      ],
      [
        el("button", {
          className: "btn",
          type: "button",
          text: "Copy Code",
          onClick: async () => {
            try {
              await navigator.clipboard.writeText(code);
              toast("Recovery code copied.");
            } catch {
              toast("Select and copy the code manually.", true);
            }
          },
        }),
        el("button", { className: "btn primary", type: "button", text: "I Saved It", onClick: closeModal }),
      ]
    );
  }

  // --- Auth Screens ---
  function renderAuthScreen() {
    const hasSuperAdmin = countActiveSuperAdmins() > 0;
    const cryptoOk = isCryptoAvailable();

    const logoFrame = el("div", { className: "logo-frame" }, [
      el("img", { src: "coap-logo.png", alt: "COAP | DA’AWATUL-RUSUL official logo" }),
    ]);

    const header = el("div", { style: "text-align:center; margin-bottom:16px;" }, [
      el("h1", { style: "margin:0; font-size:20px;", text: t("auth.login_title") }),
      el("p", {
        style: "margin:4px 0 0; font-size:12px; color:var(--muted);",
        text: t("auth.subtitle"),
      }),
    ]);

    const warningBanner = !cryptoOk
      ? el("div", {
          className: "notice err",
          style: "margin-bottom:14px;",
          text: "Web Crypto (SHA-256) is unavailable on this origin. Serve this portal via https:// or http://localhost so salted hashing works safely.",
        })
      : el("div", {
          className: "notice warn",
          style: "margin-bottom:14px;",
          text: "Local-first mode: Accounts and updates are stored in this browser until synced via coap-ecosystem-bundle-v1 JSON export/import or your optional HTTPS endpoint.",
        });

    const modeTabs = el("div", { className: "pill-row", style: "margin-bottom:14px; justify-content:center;" }, [
      el("button", {
        className: `chip${ui.authMode === "signin" ? " active" : ""}`,
        type: "button",
        text: t("auth.login_title"),
        onClick: () => {
          ui.authMode = "signin";
          render();
        },
      }),
      el("button", {
        className: `chip${ui.authMode === "register" ? " active" : ""}`,
        type: "button",
        text: t("auth.create_title"),
        onClick: () => {
          ui.authMode = "register";
          render();
        },
      }),
      el("button", {
        className: `chip${ui.authMode === "recover" ? " active" : ""}`,
        type: "button",
        text: t("auth.recover_title"),
        onClick: () => {
          ui.authMode = "recover";
          render();
        },
      }),
    ]);

    let formNode;
    if (ui.authMode === "setup" && !hasSuperAdmin) {
      const nameInput = el("input", { id: "setup-name", type: "text", placeholder: "Your full name", required: true });
      const emailInput = el("input", {
        id: "setup-email",
        type: "email",
        placeholder: "coapdaawatulrusul@gmail.com",
        required: true,
      });
      const passInput = el("input", {
        id: "setup-pass",
        type: "password",
        placeholder: "Minimum 8 characters",
        required: true,
      });
      const confirmInput = el("input", {
        id: "setup-pass-confirm",
        type: "password",
        placeholder: "Repeat passphrase",
        required: true,
      });

      formNode = el(
        "form",
        {
          onSubmit: async (ev) => {
            ev.preventDefault();
            if (!cryptoOk) {
              toast("Open this portal on https:// or localhost to enable Web Crypto.", true);
              return;
            }
            if (countActiveSuperAdmins() > 0) {
              toast("Super Administrator is already configured.", true);
              render();
              return;
            }
            const fullName = sanitizeText(nameInput.value, 120);
            const email = normalizeEmail(emailInput.value);
            const pass = passInput.value;
            if (fullName.length < 2) return toast("Enter your full name (at least 2 characters).", true);
            if (!isValidEmail(email)) return toast("Enter a valid administrator email address.", true);
            if (pass.length < 8) return toast("Passphrase must be at least 8 characters long.", true);
            if (pass !== confirmInput.value) return toast("Passphrases do not match.", true);

            const salt = generateSaltHex();
            const hash = await hashSecret(pass, salt);
            const recoveryCode = generateRecoveryCode();
            const recoveryHash = await hashRecoveryCode(recoveryCode);
            const now = Date.now();
            const id = generateId("admin");
            state.users.push({
              id,
              fullName,
              email,
              role: "SUPER_ADMIN",
              status: "ACTIVE",
              department: "Executive Leadership",
              notes: "Initial Super Administrator claimed via first-run setup.",
              passwordSalt: salt,
              passwordHash: hash,
              recoveryCodeHash: recoveryHash,
              createdAt: now,
              updatedAt: now,
              lastLoginAt: now,
            });
            session = { userId: id, fullName, email, role: "SUPER_ADMIN" };
            applyRoleLanding("SUPER_ADMIN");
            logAudit(email, "SUPER_ADMIN", "SETUP", "admin_user", id, "Initial Super Administrator account configured.");
            render();
            showRecoveryCodeOnce(recoveryCode);
          },
        },
        [
          el("div", {
            className: "notice",
            style: "margin-bottom:14px;",
            text: "First-run setup: Claim the Super Administrator account with your own passphrase. Locks permanently once configured.",
          }),
          el("div", { className: "field" }, [el("label", { for: "setup-name", text: "Full Name" }), nameInput]),
          el("div", { className: "field" }, [el("label", { for: "setup-email", text: "Administrator Email" }), emailInput]),
          el("div", { className: "field" }, [el("label", { for: "setup-pass", text: "Choose Passphrase (8+ chars)" }), passInput]),
          el("div", { className: "field" }, [el("label", { for: "setup-pass-confirm", text: "Confirm Passphrase" }), confirmInput]),
          el("button", {
            className: "btn primary",
            type: "submit",
            style: "width:100%;",
            disabled: !cryptoOk,
            text: "Create Super Administrator Account",
          }),
        ]
      );
    } else if (ui.authMode === "register") {
      const nameInput = el("input", { id: "reg-name", type: "text", placeholder: "Your full name", required: true });
      const emailInput = el("input", { id: "reg-email", type: "email", placeholder: "you@example.com", required: true });
      const passInput = el("input", { id: "reg-pass", type: "password", placeholder: "Minimum 8 characters", required: true });
      const confirmInput = el("input", { id: "reg-confirm", type: "password", placeholder: "Repeat passphrase", required: true });
      formNode = el(
        "form",
        {
          onSubmit: async (ev) => {
            ev.preventDefault();
            if (!cryptoOk) return toast("Web Crypto unavailable on this origin.", true);
            const fullName = sanitizeText(nameInput.value, 120);
            const email = normalizeEmail(emailInput.value);
            const pass = passInput.value;
            if (fullName.length < 2) return toast("Enter your full name (at least 2 characters).", true);
            if (!isValidEmail(email)) return toast("Enter a valid email address.", true);
            if (pass.length < 8) return toast("Passphrase must be at least 8 characters long.", true);
            if (pass !== confirmInput.value) return toast("Passphrases do not match.", true);
            if (state.users.some((u) => u.email === email)) {
              return toast("An account with this email already exists. Please log in.", true);
            }
            const salt = generateSaltHex();
            const hash = await hashSecret(pass, salt);
            const recoveryCode = generateRecoveryCode();
            const recoveryHash = await hashRecoveryCode(recoveryCode);
            const now = Date.now();
            const id = generateId("usr");
            // Security invariant: Public self-registration ALWAYS assigns USER role.
            state.users.push({
              id,
              fullName,
              email,
              role: "USER",
              status: "ACTIVE",
              department: "Community Learner",
              notes: "Self-registered personal account.",
              passwordSalt: salt,
              passwordHash: hash,
              recoveryCodeHash: recoveryHash,
              createdAt: now,
              updatedAt: now,
              lastLoginAt: now,
            });
            session = { userId: id, fullName, email, role: "USER" };
            applyRoleLanding("USER");
            logAudit(email, "USER", "REGISTER", "user_account", id, "New learner account registered.");
            render();
            showRecoveryCodeOnce(recoveryCode);
          },
        },
        [
          el("div", {
            className: "notice",
            style: "margin-bottom:12px;",
            text: "New accounts start with the Standard Learner role. An administrator can assign editorial, reviewer, or coordinator roles later.",
          }),
          el("div", { className: "field" }, [el("label", { for: "reg-name", text: "Full Name" }), nameInput]),
          el("div", { className: "field" }, [el("label", { for: "reg-email", text: "Email Address" }), emailInput]),
          el("div", { className: "field" }, [el("label", { for: "reg-pass", text: "Choose Passphrase (8+ chars)" }), passInput]),
          el("div", { className: "field" }, [el("label", { for: "reg-confirm", text: "Confirm Passphrase" }), confirmInput]),
          el("button", { className: "btn primary", type: "submit", style: "width:100%;", disabled: !cryptoOk, text: "Create Account & Login" }),
        ]
      );
    } else if (ui.authMode === "recover") {
      const emailInput = el("input", { id: "rec-email", type: "email", placeholder: "you@example.com", required: true });
      const codeInput = el("input", { id: "rec-code", type: "text", placeholder: "COAP-XXXX-XXXX-XXXX", required: true });
      const newPassInput = el("input", { id: "rec-pass", type: "password", placeholder: "Minimum 8 characters", required: true });
      formNode = el(
        "form",
        {
          onSubmit: async (ev) => {
            ev.preventDefault();
            if (!cryptoOk) return toast("Web Crypto unavailable on this origin.", true);
            const email = normalizeEmail(emailInput.value);
            const user = state.users.find((u) => u.email === email);
            if (!user) return toast("Account not found.", true);
            const ok = await verifyRecoveryCode(codeInput.value, user.recoveryCodeHash);
            if (!ok) {
              logAudit(email, user.role, "DENIED", "auth", user.id, "Invalid recovery code submitted.");
              return toast("Invalid recovery code.", true);
            }
            if (newPassInput.value.length < 8) {
              return toast("New passphrase must be at least 8 characters.", true);
            }
            const newSalt = generateSaltHex();
            const newHash = await hashSecret(newPassInput.value, newSalt);
            const nextCode = generateRecoveryCode();
            user.passwordSalt = newSalt;
            user.passwordHash = newHash;
            user.recoveryCodeHash = await hashRecoveryCode(nextCode);
            user.updatedAt = Date.now();
            logAudit(email, user.role, "RECOVERY", "auth", user.id, "Passphrase reset via one-time recovery code.");
            ui.authMode = "signin";
            render();
            showRecoveryCodeOnce(nextCode);
          },
        },
        [
          el("div", { className: "field" }, [el("label", { for: "rec-email", text: "Account Email" }), emailInput]),
          el("div", { className: "field" }, [el("label", { for: "rec-code", text: "One-Time Recovery Code" }), codeInput]),
          el("div", { className: "field" }, [el("label", { for: "rec-pass", text: "New Passphrase (8+ chars)" }), newPassInput]),
          el("button", { className: "btn primary", type: "submit", style: "width:100%;", text: "Reset Passphrase" }),
        ]
      );
    } else {
      const emailInput = el("input", { id: "login-email", type: "email", placeholder: "you@example.com", required: true });
      const passInput = el("input", { id: "login-pass", type: "password", placeholder: "Enter passphrase", required: true });
      formNode = el(
        "form",
        {
          onSubmit: async (ev) => {
            ev.preventDefault();
            if (!cryptoOk) return toast("Web Crypto unavailable on this origin.", true);
            const email = normalizeEmail(emailInput.value);
            const user = state.users.find((u) => u.email === email);
            if (!user) {
              logAudit(email, "UNKNOWN", "DENIED", "auth", email, "Failed sign-in attempt (account not found).");
              return toast("Invalid email or passphrase.", true);
            }
            if (user.status !== "ACTIVE") {
              logAudit(email, user.role, "DENIED", "auth", user.id, "Blocked sign-in on suspended account.");
              return toast("This account is suspended. Contact the Super Administrator.", true);
            }
            const ok = await verifySecret(passInput.value, user.passwordSalt, user.passwordHash);
            if (!ok) {
              logAudit(email, user.role, "DENIED", "auth", user.id, "Invalid passphrase supplied.");
              return toast("Invalid email or passphrase.", true);
            }
            user.lastLoginAt = Date.now();
            user.updatedAt = Date.now();
            session = { userId: user.id, fullName: user.fullName, email: user.email, role: user.role };
            applyRoleLanding(user.role);
            logAudit(email, user.role, "LOGIN", "auth", user.id, `Signed in (${roleLabel(user.role)}).`);
            render();
          },
        },
        [
          el("div", { className: "field" }, [el("label", { for: "login-email", text: "Email Address" }), emailInput]),
          el("div", { className: "field" }, [el("label", { for: "login-pass", text: "Passphrase" }), passInput]),
          el("button", { className: "btn primary", type: "submit", style: "width:100%;", text: "Login" }),
        ]
      );
    }

    const setupLink =
      !hasSuperAdmin && ui.authMode !== "setup"
        ? el("div", { className: "notice", style: "margin-top:14px; text-align:center;" }, [
            el("div", { style: "margin-bottom:8px; font-size:12px;", text: "First-time organisation owner?" }),
            el("button", {
              className: "btn gold sm",
              type: "button",
              text: "Set Up Super Administrator",
              onClick: () => {
                ui.authMode = "setup";
                render();
              },
            }),
          ])
        : null;

    const themeRow = el("div", { style: "margin-top:14px; display:flex; gap:8px; justify-content:center; align-items:center; flex-wrap:wrap;" }, [
      buildLanguageSelect((code) => setLanguageCode(code)),
      el("button", {
        className: "btn sm",
        type: "button",
        text: state.theme === "dark" ? t("common.light") : t("common.dark"),
        onClick: toggleTheme,
      }),
    ]);

    return el("div", { className: "auth-shell" }, [
      el("div", { className: "auth-card" }, [logoFrame, header, warningBanner, modeTabs, formNode, setupLink, themeRow]),
    ]);
  }

  function renderAccountTab() {
    const user = state.users.find((u) => u.id === session.userId);
    const perms = ROLE_PERMISSIONS[session.role] || [];
    const nameIn = el("input", { id: "prof-name", type: "text", value: session.fullName });
    const deptIn = el("input", { id: "prof-dept", type: "text", value: user?.department || "Community Learner" });
    const notesIn = el("textarea", { id: "prof-notes", rows: "2", text: user?.notes || "" });

    const profileCard = el("div", { className: "card" }, [
      el("div", { className: "row-between" }, [
        el("div", {}, [
          el("h3", { style: "margin:0;", text: session.fullName }),
          el("div", { style: "font-size:13px; color:var(--muted);", text: session.email }),
        ]),
        el("span", { className: "badge pub", text: roleLabel(session.role) }),
      ]),
      el("p", {
        style: "margin:10px 0 0; font-size:13px; color:var(--muted);",
        text: `Group / Department: ${user?.department || "Community Learner"}`,
      }),
    ]);

    const publishedResources = state.content.filter((c) => c.status === "PUBLISHED").length;
    const offlineResources = state.content.filter((c) => c.status === "PUBLISHED" && c.isOfflineApproved).length;
    const summaryGrid = el("div", { className: "stats-grid" }, [
      el("div", { className: "stat-card" }, [el("div", { className: "label", text: "Published Resources" }), el("div", { className: "val", text: publishedResources })]),
      el("div", { className: "stat-card" }, [el("div", { className: "label", text: "Offline-Approved Packs" }), el("div", { className: "val", text: offlineResources })]),
      el("div", { className: "stat-card" }, [el("div", { className: "label", text: "Assigned Permissions" }), el("div", { className: "val", text: perms.length })]),
    ]);

    const respCard = el("div", { className: "card" }, [
      el("h3", { style: "margin:0 0 10px;", text: t("account.responsibilities") }),
      el(
        "ul",
        { style: "margin:0; padding-inline-start:18px; display:flex; flex-direction:column; gap:6px; font-size:13px;" },
        roleResponsibilities(session.role).map((item) => el("li", { text: item }))
      ),
    ]);

    const editCard = el("div", { className: "card" }, [
      el("h3", { style: "margin:0 0 12px;", text: t("account.edit_profile") }),
      el("div", { className: "field" }, [el("label", { for: "prof-name", text: "Full Name" }), nameIn]),
      el("div", { className: "field" }, [el("label", { for: "prof-dept", text: t("account.department") }), deptIn]),
      el("div", { className: "field" }, [el("label", { for: "prof-notes", text: t("account.notes") }), notesIn]),
      el("button", {
        className: "btn primary",
        type: "button",
        text: t("account.save_profile"),
        onClick: () => {
          const cleanName = sanitizeText(nameIn.value, 120);
          if (cleanName.length < 2) return toast("Full name must be at least 2 characters.", true);
          if (!user) return toast("Account record not found.", true);
          user.fullName = cleanName;
          user.department = sanitizeText(deptIn.value || "Community Learner", 80);
          user.notes = sanitizeText(notesIn.value, 1_000);
          user.updatedAt = Date.now();
          session.fullName = cleanName;
          logAudit(user.email, user.role, "PROFILE_UPDATE", "user_account", user.id, "Updated own profile details.");
          toast("Profile updated.");
          render();
        },
      }),
    ]);

    const deletePassIn = el("input", { id: "prof-delete-pass", type: "password", placeholder: "Enter passphrase to confirm" });
    const dangerCard = el("div", { className: "card", style: "border-color:#b3261e;" }, [
      el("h3", { style: "margin:0 0 8px; color:#b3261e;", text: "Delete My Account" }),
      el("p", {
        style: "margin:0 0 10px; font-size:13px; color:var(--muted);",
        text: "Permanently deletes your account record from this portal. The last active Super Administrator cannot be deleted.",
      }),
      el("div", { className: "field" }, [el("label", { for: "prof-delete-pass", text: "Confirm Passphrase" }), deletePassIn]),
      el("button", {
        className: "btn danger",
        type: "button",
        text: "Delete My Account",
        onClick: async () => {
          if (!user) return toast("Account record not found.", true);
          const pass = deletePassIn.value || "";
          if (!pass) return toast("Enter your passphrase to confirm account deletion.", true);
          const checkHash = await hashSecret(pass, user.passwordSalt);
          if (checkHash !== user.passwordHash) {
            logAudit(user.email, user.role, "DENIED", "user_account", user.id, "Account deletion blocked: invalid passphrase.");
            return toast("Incorrect passphrase. Account was not deleted.", true);
          }
          const activeSupers = state.users.filter((u) => u.role === "SUPER_ADMIN" && u.status === "ACTIVE").length;
          if (user.role === "SUPER_ADMIN" && activeSupers <= 1) {
            logAudit(user.email, user.role, "DENIED", "user_account", user.id, "Blocked deletion of last active Super Administrator.");
            return toast("Cannot delete the last active Super Administrator.", true);
          }
          state.users = state.users.filter((u) => u.id !== user.id);
          logAudit(user.email, user.role, "DELETE", "user_account", user.id, "Account self-deleted by owner.");
          saveState();
          session = null;
          toast("Account deleted securely.");
          render();
        },
      }),
    ]);

    const legalCard = el("div", { className: "card" }, [
      el("h3", { style: "margin:0 0 6px;", text: "Privacy Policy, Terms & Support" }),
      el("p", {
        style: "margin:0; font-size:13px; color:var(--muted);",
        text: "COAP | DA’AWATUL-RUSUL stores records locally in browser storage until synced via sanitized coap-ecosystem-bundle-v1 JSON bundles (no password hashes or recovery secrets exported). Support: coapdaawatulrusul@gmail.com · Zomba, Malawi.",
      }),
    ]);

    return el("div", { style: "display:flex; flex-direction:column; gap:16px;" }, [profileCard, summaryGrid, respCard, editCard, legalCard, dangerCard]);
  }

  // --- Tabs ---
  function renderDashboardTab() {
    const total = state.content.length;
    const published = state.content.filter((c) => c.status === "PUBLISHED").length;
    const review = state.content.filter((c) => c.status === "IN_REVIEW").length;
    const scheduled = state.content.filter((c) => c.status === "SCHEDULED").length;
    const draft = state.content.filter((c) => c.status === "DRAFT").length;
    const archived = state.content.filter((c) => c.status === "ARCHIVED").length;
    const offlineOk = state.content.filter((c) => c.isOfflineApproved && c.status === "PUBLISHED").length;
    const admins = state.users.filter((u) => canAccessPanel(u.role)).length;
    const suspended = state.users.filter((u) => u.status === "SUSPENDED").length;
    const lastBackupSetting = state.settings.find((s) => s.key === "backup.last_export_at");
    const lastBackupTs = lastBackupSetting ? Number(lastBackupSetting.value) : 0;

    const stats = [
      { label: "Total Content Records", val: total },
      { label: "Published Live", val: published },
      { label: "Awaiting Review", val: review },
      { label: "Offline Approved", val: offlineOk },
      { label: "Total Accounts", val: state.users.length },
      { label: "Active Staff / Admins", val: admins },
      { label: "Suspended Accounts", val: suspended },
      { label: "Audit Log Events", val: state.auditLogs.length },
    ];

    const statsGrid = el(
      "div",
      { className: "stats-grid" },
      stats.map((s) =>
        el("div", { className: "stat-card" }, [
          el("div", { className: "label", text: s.label }),
          el("div", { className: "val", text: s.val }),
        ])
      )
    );

    const workflowItems = [
      { label: "Published", count: published },
      { label: "In Review", count: review },
      { label: "Scheduled", count: scheduled },
      { label: "Draft", count: draft },
      { label: "Archived", count: archived },
    ];
    const denom = Math.max(1, total);

    const workflowCard = el("div", { className: "card" }, [
      el("h3", { style: "margin:0 0 12px;", text: "Content Publication Pipeline" }),
      ...workflowItems.map((w) =>
        el("div", { style: "margin-bottom:10px;" }, [
          el("div", { className: "row-between", style: "font-size:12px;" }, [
            el("span", { text: w.label }),
            el("strong", { text: `${w.count} (${Math.round((w.count / denom) * 100)}%)` }),
          ]),
          el("div", { className: "progress-bar" }, [
            el("div", { className: "progress-fill", style: `width:${Math.round((w.count / denom) * 100)}%` }),
          ]),
        ])
      ),
    ]);

    const shortcutsCard = el("div", { className: "card" }, [
      el("h3", { style: "margin:0 0 10px;", text: "Quick Management & System Health" }),
      el("div", { className: "pill-row", style: "margin-bottom:12px;" }, [
        el("button", { className: "btn primary sm", text: "New Content Item", onClick: () => openContentEditor(null) }),
        el("button", {
          className: "btn sm",
          text: "Review Queue",
          onClick: () => {
            ui.activeTab = "content";
            ui.contentStatus = "IN_REVIEW";
            render();
          },
        }),
        el("button", {
          className: "btn sm",
          text: "Manage Users",
          onClick: () => {
            ui.activeTab = "users";
            render();
          },
        }),
        el("button", {
          className: "btn gold sm",
          text: "Export Sync Bundle",
          onClick: handleExportBundle,
        }),
      ]),
      el("div", { style: "font-size:13px; color:var(--muted); display:flex; flex-direction:column; gap:4px;" }, [
        el("div", { text: `Schema: ${SCHEMA_VERSION}` }),
        el("div", { text: `Storage Engine: Browser localStorage (portable JSON sync with Android Room v3)` }),
        el("div", { text: `Last Backup Export: ${formatDateTime(lastBackupTs)}` }),
      ]),
    ]);

    const recentLogs = state.auditLogs.slice(0, 6);
    const logsCard = el("div", { className: "card" }, [
      el("div", { className: "row-between", style: "margin-bottom:10px;" }, [
        el("h3", { style: "margin:0;", text: "Recent Security & Activity Logs" }),
        el("button", {
          className: "btn sm",
          text: "View All",
          onClick: () => {
            ui.activeTab = "audit";
            render();
          },
        }),
      ]),
      recentLogs.length === 0
        ? el("p", { style: "color:var(--muted); font-size:13px; margin:0;", text: "No audit events recorded yet." })
        : el(
            "div",
            { className: "table-wrap" },
            el("table", {}, [
              el("thead", {}, [
                el("tr", {}, [
                  el("th", { text: "Action" }),
                  el("th", { text: "Actor" }),
                  el("th", { text: "Summary" }),
                  el("th", { text: "Time" }),
                ]),
              ]),
              el(
                "tbody",
                {},
                recentLogs.map((l) =>
                  el("tr", {}, [
                    el("td", {}, [el("span", { className: `badge${l.action === "DENIED" ? " err" : ""}`, text: l.action })]),
                    el("td", { text: `${l.actorEmail}` }),
                    el("td", { text: l.summary }),
                    el("td", { text: formatDateTime(l.timestamp) }),
                  ])
                )
              ),
            ])
          ),
    ]);

    return el("div", { style: "display:flex; flex-direction:column; gap:16px;" }, [
      el("div", {
        className: "notice",
        text: "All counts below are computed live from stored records. To synchronize with the Android app, export/import a coap-ecosystem-bundle-v1 JSON file or configure a custom HTTPS endpoint in Settings & Sync.",
      }),
      statsGrid,
      workflowCard,
      shortcutsCard,
      logsCard,
    ]);
  }

  function renderContentCmsTab() {
    const q = ui.contentSearch.trim().toLowerCase();
    const filtered = state.content.filter((c) => {
      if (ui.contentDomain !== "ALL" && c.domain !== ui.contentDomain) return false;
      if (ui.contentStatus !== "ALL" && c.status !== ui.contentStatus) return false;
      if (q) {
        const hay = `${c.title} ${c.subtitle} ${c.category} ${c.sourceEdition} ${c.body}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });

    const canCreate =
      hasPermission(session.role, "MANAGE_CONTENT") ||
      hasPermission(session.role, "MANAGE_DAWAH") ||
      hasPermission(session.role, "MANAGE_ANNOUNCEMENTS");
    const canReview = hasPermission(session.role, "REVIEW_PUBLISH");

    const searchInput = el("input", {
      type: "search",
      placeholder: "Search title, category, edition...",
      value: ui.contentSearch,
      style: "max-width:300px; border:1px solid var(--border); background:var(--surface); padding:8px 12px; border-radius:10px;",
      onInput: (ev) => {
        ui.contentSearch = ev.target.value;
        render();
      },
    });

    const domainSelect = el(
      "select",
      {
        style: "border:1px solid var(--border); background:var(--surface); padding:8px 12px; border-radius:10px;",
        onChange: (ev) => {
          ui.contentDomain = ev.target.value;
          render();
        },
      },
      [
        el("option", { value: "ALL", text: "All Domains", selected: ui.contentDomain === "ALL" }),
        ...DOMAINS.map((d) =>
          el("option", { value: d.key, text: d.label, selected: ui.contentDomain === d.key })
        ),
      ]
    );

    const statusChips = el("div", { className: "pill-row", style: "margin-top:10px;" }, [
      el("button", {
        className: `chip${ui.contentStatus === "ALL" ? " active" : ""}`,
        type: "button",
        text: "All Statuses",
        onClick: () => {
          ui.contentStatus = "ALL";
          render();
        },
      }),
      ...STATUSES.map((s) =>
        el("button", {
          className: `chip${ui.contentStatus === s.key ? " active" : ""}`,
          type: "button",
          text: s.label,
          onClick: () => {
            ui.contentStatus = s.key;
            render();
          },
        })
      ),
    ]);

    const toolbar = el("div", { className: "card" }, [
      el("div", { className: "row-between" }, [
        el("div", { className: "pill-row" }, [searchInput, domainSelect]),
        canCreate
          ? el("button", {
              className: "btn primary",
              type: "button",
              text: "+ Add Content",
              onClick: () => openContentEditor(null),
            })
          : null,
      ]),
      statusChips,
    ]);

    const listCard = el("div", { className: "card" }, [
      el("div", { className: "row-between", style: "margin-bottom:10px;" }, [
        el("h3", { style: "margin:0;", text: `Content Records (${filtered.length})` }),
      ]),
      filtered.length === 0
        ? el("p", { style: "color:var(--muted); margin:0;", text: "No records match the current filters." })
        : el(
            "div",
            { className: "table-wrap" },
            el("table", {}, [
              el("thead", {}, [
                el("tr", {}, [
                  el("th", { text: "Title & Source" }),
                  el("th", { text: "Domain" }),
                  el("th", { text: "Status" }),
                  el("th", { text: "Flags" }),
                  el("th", { text: "Actions" }),
                ]),
              ]),
              el(
                "tbody",
                {},
                filtered.map((item) => {
                  const statusClass =
                    item.status === "PUBLISHED" ? "pub" : item.status === "IN_REVIEW" ? "rev" : "";
                  const allowEdit =
                    canManageContentDomain(session.role, item.domain) ||
                    hasPermission(session.role, "MANAGE_CONTENT");
                  const allowPublishAnnouncement =
                    item.domain === "ANNOUNCEMENT" && hasPermission(session.role, "MANAGE_ANNOUNCEMENTS");

                  const actions = el("div", { className: "pill-row" }, [
                    allowEdit
                      ? el("button", {
                          className: "btn sm",
                          text: "Edit",
                          onClick: () => openContentEditor(item),
                        })
                      : null,
                    item.status === "DRAFT"
                      ? el("button", {
                          className: "btn sm",
                          text: "Submit",
                          onClick: () => transitionContent(item.id, "IN_REVIEW"),
                        })
                      : null,
                    canReview && item.status === "IN_REVIEW"
                      ? el("button", {
                          className: "btn sm",
                          text: "Approve",
                          onClick: () => transitionContent(item.id, "APPROVED"),
                        })
                      : null,
                    (canReview || allowPublishAnnouncement) && item.status !== "SCHEDULED" && item.status !== "PUBLISHED"
                      ? el("button", {
                          className: "btn sm",
                          text: "Schedule +24h",
                          onClick: () => transitionContent(item.id, "SCHEDULED", Date.now() + 86_400_000),
                        })
                      : null,
                    (canReview || allowPublishAnnouncement) && item.status !== "PUBLISHED"
                      ? el("button", {
                          className: "btn primary sm",
                          text: "Publish",
                          onClick: () => transitionContent(item.id, "PUBLISHED"),
                        })
                      : null,
                    (canReview || allowPublishAnnouncement) && item.status !== "ARCHIVED"
                      ? el("button", {
                          className: "btn sm",
                          text: "Archive",
                          onClick: () => transitionContent(item.id, "ARCHIVED"),
                        })
                      : null,
                    allowEdit
                      ? el("button", {
                          className: "btn danger sm",
                          text: "Delete",
                          onClick: () => confirmDeleteContent(item),
                        })
                      : null,
                  ]);

                  return el("tr", {}, [
                    el("td", {}, [
                      el("strong", { text: item.title }),
                      item.subtitle ? el("div", { style: "font-size:12px; color:var(--muted);", text: item.subtitle }) : null,
                      item.sourceEdition
                        ? el("div", { style: "font-size:11px; color:var(--muted);", text: `Source: ${item.sourceEdition}` })
                        : null,
                    ]),
                    el("td", { text: domainLabel(item.domain) }),
                    el("td", {}, [
                      el("span", { className: `badge ${statusClass}`, text: statusLabel(item.status) }),
                      item.scheduledAt && item.status === "SCHEDULED"
                        ? el("div", { style: "font-size:11px; color:var(--muted); margin-top:3px;", text: formatDateTime(item.scheduledAt) })
                        : null,
                    ]),
                    el("td", {}, [
                      el("div", { className: "pill-row" }, [
                        el("span", { className: "badge", text: item.language || "EN" }),
                        item.isOfflineApproved ? el("span", { className: "badge pub", text: "Offline OK" }) : null,
                        item.isFeatured ? el("span", { className: "badge rev", text: "Featured" }) : null,
                      ]),
                    ]),
                    el("td", {}, [actions]),
                  ]);
                })
              ),
            ])
          ),
    ]);

    return el("div", { style: "display:flex; flex-direction:column; gap:16px;" }, [toolbar, listCard]);
  }

  function openContentEditor(existing) {
    const canReview = hasPermission(session.role, "REVIEW_PUBLISH");
    const isNew = !existing;
    const domainSel = el(
      "select",
      { id: "cnt-domain" },
      DOMAINS.map((d) =>
        el("option", { value: d.key, text: d.label, selected: (existing?.domain || "ARTICLE") === d.key })
      )
    );
    const titleIn = el("input", { id: "cnt-title", type: "text", value: existing?.title || "", placeholder: "Title" });
    const subIn = el("input", { id: "cnt-sub", type: "text", value: existing?.subtitle || "", placeholder: "Subtitle" });
    const catIn = el("input", { id: "cnt-cat", type: "text", value: existing?.category || "General", placeholder: "Category" });
    const langSel = el(
      "select",
      { id: "cnt-lang" },
      ["EN", "NY", "AR", "ALL"].map((l) =>
        el("option", { value: l, text: l, selected: (existing?.language || "EN") === l })
      )
    );
    const statusSel = el(
      "select",
      { id: "cnt-status" },
      STATUSES.map((s) =>
        el("option", { value: s.key, text: s.label, selected: (existing?.status || "DRAFT") === s.key })
      )
    );
    const sourceIn = el("input", {
      id: "cnt-source",
      type: "text",
      value: existing?.sourceEdition || "",
      placeholder: "Verified source / edition attribution",
    });
    const urlIn = el("input", {
      id: "cnt-url",
      type: "url",
      value: existing?.mediaUrl || "",
      placeholder: "https://... (optional)",
    });
    const arabicIn = el("textarea", {
      id: "cnt-ar",
      rows: "3",
      dir: "rtl",
      placeholder: "Optional Arabic text",
      text: existing?.arabicText || "",
    });
    const bodyIn = el("textarea", {
      id: "cnt-body",
      rows: "6",
      placeholder: "Full content body...",
      text: existing?.body || "",
    });
    const offlineChk = el("input", { id: "cnt-offline", type: "checkbox", checked: Boolean(existing?.isOfflineApproved) });
    const featChk = el("input", { id: "cnt-feat", type: "checkbox", checked: Boolean(existing?.isFeatured) });

    openModal(
      isNew ? "Create Content Item" : "Edit Content Item",
      [
        el("div", { className: "field" }, [el("label", { for: "cnt-domain", text: "Domain" }), domainSel]),
        el("div", { className: "field" }, [el("label", { for: "cnt-title", text: "Title *" }), titleIn]),
        el("div", { className: "field" }, [el("label", { for: "cnt-sub", text: "Subtitle" }), subIn]),
        el("div", { className: "field" }, [el("label", { for: "cnt-cat", text: "Category" }), catIn]),
        el("div", { className: "field" }, [el("label", { for: "cnt-lang", text: "Language" }), langSel]),
        el("div", { className: "field" }, [
          el("label", {
            for: "cnt-status",
            text: canReview ? "Workflow Status" : "Workflow Status (Publishing routes to Review)",
          }),
          statusSel,
        ]),
        el("div", { className: "field" }, [el("label", { for: "cnt-source", text: "Source / Edition" }), sourceIn]),
        el("div", { className: "field" }, [el("label", { for: "cnt-url", text: "Media / Download URL (http/https)" }), urlIn]),
        el("div", { className: "field" }, [el("label", { for: "cnt-ar", text: "Arabic Text (RTL)" }), arabicIn]),
        el("div", { className: "field" }, [el("label", { for: "cnt-body", text: "Body Content" }), bodyIn]),
        el("div", { className: "pill-row" }, [
          el("label", { style: "display:flex; align-items:center; gap:6px; font-size:13px;" }, [offlineChk, "Approved for Offline Reading"]),
          el("label", { style: "display:flex; align-items:center; gap:6px; font-size:13px;" }, [featChk, "Featured"]),
        ]),
      ],
      [
        el("button", { className: "btn", type: "button", text: "Cancel", onClick: closeModal }),
        el("button", {
          className: "btn primary",
          type: "button",
          text: isNew ? "Create" : "Save Changes",
          onClick: () => {
            const domain = domainSel.value;
            if (!canManageContentDomain(session.role, domain) && !hasPermission(session.role, "MANAGE_CONTENT")) {
              logAudit(session.email, session.role, "DENIED", "admin_content", existing?.id || "new", `Unauthorized edit in ${domainLabel(domain)}`);
              return toast(`Your role cannot edit items in ${domainLabel(domain)}.`, true);
            }
            const title = sanitizeText(titleIn.value, 200);
            if (title.length < 2) return toast("Title must be at least 2 characters.", true);
            const mediaUrl = urlIn.value.trim();
            if (!isSafeExternalUrl(mediaUrl)) {
              return toast("Media/download URL must begin with https:// or http://.", true);
            }
            let targetStatus = statusSel.value;
            if (
              ["APPROVED", "SCHEDULED", "PUBLISHED"].includes(targetStatus) &&
              !canReview &&
              !(domain === "ANNOUNCEMENT" && hasPermission(session.role, "MANAGE_ANNOUNCEMENTS"))
            ) {
              targetStatus = "IN_REVIEW";
            }
            const now = Date.now();
            const record = {
              id: existing?.id || generateId("cnt"),
              domain,
              title,
              subtitle: sanitizeText(subIn.value, 240),
              category: sanitizeText(catIn.value || "General", 80),
              language: langSel.value,
              status: targetStatus,
              sourceEdition: sanitizeText(sourceIn.value, 240),
              mediaUrl,
              arabicText: sanitizeText(arabicIn.value, 12_000),
              body: sanitizeText(bodyIn.value, 40_000),
              isOfflineApproved: offlineChk.checked,
              isFeatured: featChk.checked,
              scheduledAt: existing?.scheduledAt ?? null,
              publishedAt: targetStatus === "PUBLISHED" ? existing?.publishedAt || now : existing?.publishedAt ?? null,
              authorEmail: existing?.authorEmail || session.email,
              reviewerEmail: ["APPROVED", "PUBLISHED"].includes(targetStatus) ? session.email : existing?.reviewerEmail || "",
              sortOrder: existing?.sortOrder || 0,
              createdAt: existing?.createdAt || now,
              updatedAt: now,
            };
            const idx = state.content.findIndex((c) => c.id === record.id);
            if (idx >= 0) state.content[idx] = record;
            else state.content.unshift(record);
            const action = isNew ? "CREATE" : "UPDATE";
            logAudit(session.email, session.role, action, "admin_content", record.id, `${action} [${domainLabel(domain)}] ${record.title} (${record.status})`);
            closeModal();
            toast(`Saved "${record.title}" (${statusLabel(record.status)}).`);
            render();
          },
        }),
      ]
    );
  }

  function transitionContent(id, newStatus, scheduledAt = null) {
    const item = state.content.find((c) => c.id === id);
    if (!item) return toast("Content item not found.", true);
    const needsReviewPerm = ["APPROVED", "SCHEDULED", "PUBLISHED", "ARCHIVED"].includes(newStatus);
    const allowAnn = item.domain === "ANNOUNCEMENT" && hasPermission(session.role, "MANAGE_ANNOUNCEMENTS");
    if (needsReviewPerm && !hasPermission(session.role, "REVIEW_PUBLISH") && !allowAnn) {
      logAudit(session.email, session.role, "DENIED", "admin_content", id, `Unauthorized transition to ${newStatus}`);
      return toast(`Only Reviewers, Admins, or Super Admins can set ${statusLabel(newStatus)}.`, true);
    }
    const prev = item.status;
    item.status = newStatus;
    if (newStatus === "SCHEDULED" && scheduledAt) item.scheduledAt = scheduledAt;
    if (newStatus === "PUBLISHED") item.publishedAt = Date.now();
    if (needsReviewPerm) item.reviewerEmail = session.email;
    item.updatedAt = Date.now();
    logAudit(session.email, session.role, "STATUS_CHANGE", "admin_content", id, `${item.title}: ${prev} -> ${newStatus}`);
    toast(`Updated status to ${statusLabel(newStatus)}.`);
    render();
  }

  function confirmDeleteContent(item) {
    openModal(
      "Delete Content Record",
      [el("p", { style: "margin:0;", text: `Permanently delete "${item.title}"? This action is logged in Audit Logs.` })],
      [
        el("button", { className: "btn", text: "Cancel", onClick: closeModal }),
        el("button", {
          className: "btn danger",
          text: "Delete",
          onClick: () => {
            if (!canManageContentDomain(session.role, item.domain) && !hasPermission(session.role, "MANAGE_CONTENT")) {
              logAudit(session.email, session.role, "DENIED", "admin_content", item.id, "Unauthorized delete attempt.");
              closeModal();
              return toast("Permission denied.", true);
            }
            state.content = state.content.filter((c) => c.id !== item.id);
            logAudit(session.email, session.role, "DELETE", "admin_content", item.id, `Deleted [${domainLabel(item.domain)}] ${item.title}`);
            closeModal();
            toast(`Deleted "${item.title}".`);
            render();
          },
        }),
      ]
    );
  }

  function renderUsersRbacTab() {
    const canManageUsers =
      hasPermission(session.role, "MANAGE_USERS") || hasPermission(session.role, "MANAGE_ADMINS");
    const q = ui.userSearch.trim().toLowerCase();
    const filtered = state.users.filter((u) => {
      if (ui.userRoleFilter !== "ALL" && u.role !== ui.userRoleFilter) return false;
      if (q && !`${u.fullName} ${u.email} ${u.department}`.toLowerCase().includes(q)) return false;
      return true;
    });

    const toolbar = el("div", { className: "card" }, [
      el("div", { className: "row-between" }, [
        el("div", { className: "pill-row" }, [
          el("input", {
            type: "search",
            placeholder: "Search name, email, department...",
            value: ui.userSearch,
            style: "max-width:260px; border:1px solid var(--border); background:var(--surface); padding:8px 12px; border-radius:10px;",
            onInput: (ev) => {
              ui.userSearch = ev.target.value;
              render();
            },
          }),
          el(
            "select",
            {
              style: "border:1px solid var(--border); background:var(--surface); padding:8px 12px; border-radius:10px;",
              onChange: (ev) => {
                ui.userRoleFilter = ev.target.value;
                render();
              },
            },
            [
              el("option", { value: "ALL", text: "All Roles", selected: ui.userRoleFilter === "ALL" }),
              ...ROLES.map((r) =>
                el("option", { value: r.key, text: r.label, selected: ui.userRoleFilter === r.key })
              ),
            ]
          ),
        ]),
        canManageUsers
          ? el("button", { className: "btn primary", text: "+ Add Account", onClick: () => openUserEditor(null) })
          : null,
      ]),
    ]);

    const usersTable = el("div", { className: "card" }, [
      el("h3", { style: "margin:0 0 10px;", text: `Users & Administrators (${filtered.length})` }),
      el(
        "div",
        { className: "table-wrap" },
        el("table", {}, [
          el("thead", {}, [
            el("tr", {}, [
              el("th", { text: "Name & Email" }),
              el("th", { text: "Role" }),
              el("th", { text: "Status" }),
              el("th", { text: "Department" }),
              el("th", { text: "Actions" }),
            ]),
          ]),
          el(
            "tbody",
            {},
            filtered.map((u) =>
              el("tr", {}, [
                el("td", {}, [
                  el("strong", { text: u.fullName }),
                  el("div", { style: "font-size:12px; color:var(--muted);", text: u.email }),
                ]),
                el("td", {}, [el("span", { className: "badge", text: roleLabel(u.role) })]),
                el("td", {}, [
                  el("span", {
                    className: `badge ${u.status === "ACTIVE" ? "pub" : "err"}`,
                    text: u.status,
                  }),
                ]),
                el("td", { text: u.department || "General" }),
                el("td", {}, [
                  el("div", { className: "pill-row" }, [
                    canManageUsers
                      ? el("button", { className: "btn sm", text: "Edit", onClick: () => openUserEditor(u) })
                      : null,
                    canManageUsers && u.id !== session.userId
                      ? el("button", {
                          className: "btn danger sm",
                          text: "Remove",
                          onClick: () => confirmDeleteUser(u),
                        })
                      : null,
                  ]),
                ]),
              ])
            )
          ),
        ])
      ),
    ]);

    const matrixCard = el("div", { className: "card" }, [
      el("h3", { style: "margin:0 0 10px;", text: "Role-Based Access Control (RBAC) Matrix" }),
      el(
        "div",
        { className: "table-wrap" },
        el("table", {}, [
          el("thead", {}, [
            el("tr", {}, [
              el("th", { text: "Permission" }),
              ...ROLES.map((r) => el("th", { text: r.label.split(" ")[0] })),
            ]),
          ]),
          el(
            "tbody",
            {},
            PERMISSIONS.map((p) =>
              el("tr", {}, [
                el("td", { text: p.label }),
                ...ROLES.map((r) =>
                  el("td", {
                    style: "text-align:center;",
                    text: hasPermission(r.key, p.key) ? "Yes" : "—",
                  })
                ),
              ])
            )
          ),
        ])
      ),
    ]);

    return el("div", { style: "display:flex; flex-direction:column; gap:16px;" }, [toolbar, usersTable, matrixCard]);
  }

  function openUserEditor(existing) {
    const allowedRoles = assignableRoles(session.role);
    if (allowedRoles.length === 0) {
      return toast("Your role cannot assign or edit accounts.", true);
    }
    const nameIn = el("input", { id: "usr-name", type: "text", value: existing?.fullName || "" });
    const emailIn = el("input", { id: "usr-email", type: "email", value: existing?.email || "" });
    const roleOptions = existing && !allowedRoles.some((r) => r.key === existing.role)
      ? [ROLES.find((r) => r.key === existing.role) || { key: existing.role, label: existing.role }, ...allowedRoles]
      : allowedRoles;
    const roleSel = el(
      "select",
      { id: "usr-role" },
      roleOptions.map((r) =>
        el("option", { value: r.key, text: r.label, selected: (existing?.role || allowedRoles[0].key) === r.key })
      )
    );
    const statusSel = el(
      "select",
      { id: "usr-status" },
      ACCOUNT_STATUSES.map((s) =>
        el("option", { value: s.key, text: s.label, selected: (existing?.status || "ACTIVE") === s.key })
      )
    );
    const deptIn = el("input", { id: "usr-dept", type: "text", value: existing?.department || "General" });
    const notesIn = el("textarea", { id: "usr-notes", rows: "2", text: existing?.notes || "" });
    const passIn = el("input", {
      id: "usr-pass",
      type: "password",
      placeholder: existing ? "Leave blank to keep existing passphrase" : "8+ chars (required for staff/admin)",
    });

    openModal(
      existing ? "Edit Account" : "Create Account",
      [
        el("div", { className: "field" }, [el("label", { for: "usr-name", text: "Full Name *" }), nameIn]),
        el("div", { className: "field" }, [el("label", { for: "usr-email", text: "Email *" }), emailIn]),
        el("div", { className: "field" }, [el("label", { for: "usr-role", text: "Role" }), roleSel]),
        el("div", { className: "field" }, [el("label", { for: "usr-status", text: "Account Status" }), statusSel]),
        el("div", { className: "field" }, [el("label", { for: "usr-dept", text: "Department" }), deptIn]),
        el("div", { className: "field" }, [el("label", { for: "usr-notes", text: "Notes" }), notesIn]),
        el("div", { className: "field" }, [el("label", { for: "usr-pass", text: "Passphrase" }), passIn]),
      ],
      [
        el("button", { className: "btn", text: "Cancel", onClick: closeModal }),
        el("button", {
          className: "btn primary",
          text: existing ? "Save Changes" : "Create Account",
          onClick: async () => {
            const role = roleSel.value;
            const status = statusSel.value;
            const isAdminTarget = role === "SUPER_ADMIN" || role === "ADMIN";
            const needed = isAdminTarget ? "MANAGE_ADMINS" : "MANAGE_USERS";
            if (!hasPermission(session.role, needed)) {
              logAudit(session.email, session.role, "DENIED", "admin_user", existing?.id || "new", `Missing ${needed}`);
              return toast("Permission denied for this role.", true);
            }
            if (!assignableRoles(session.role).some((r) => r.key === role)) {
              return toast(`Your role cannot assign ${roleLabel(role)}.`, true);
            }
            const fullName = sanitizeText(nameIn.value, 120);
            const email = normalizeEmail(emailIn.value);
            if (fullName.length < 2) return toast("Full name must be at least 2 characters.", true);
            if (!isValidEmail(email)) return toast("Enter a valid email address.", true);
            if (existing?.role === "SUPER_ADMIN" && session.role !== "SUPER_ADMIN") {
              return toast("Only a Super Administrator can modify a Super Administrator.", true);
            }
            if (existing?.role === "SUPER_ADMIN" && (role !== "SUPER_ADMIN" || status === "SUSPENDED") && countActiveSuperAdmins() <= 1) {
              return toast("Cannot suspend or demote the last active Super Administrator.", true);
            }
            const duplicate = state.users.find((u) => u.email === email && u.id !== existing?.id);
            if (duplicate) return toast(`An account with email ${email} already exists.`, true);

            let salt = existing?.passwordSalt || "";
            let hash = existing?.passwordHash || "";
            let recoveryHash = existing?.recoveryCodeHash || "";
            let generatedCode = null;
            if (passIn.value) {
              if (!isCryptoAvailable()) return toast("Web Crypto unavailable on this origin.", true);
              if (passIn.value.length < 8) return toast("Passphrase must be at least 8 characters.", true);
              salt = generateSaltHex();
              hash = await hashSecret(passIn.value, salt);
              if (canAccessPanel(role) && !recoveryHash) {
                generatedCode = generateRecoveryCode();
                recoveryHash = await hashRecoveryCode(generatedCode);
              }
            } else if (!existing && canAccessPanel(role)) {
              return toast("Provide an initial passphrase (8+ characters) for staff/admin accounts.", true);
            }

            const now = Date.now();
            const record = {
              id: existing?.id || generateId("usr"),
              fullName,
              email,
              role,
              status,
              department: sanitizeText(deptIn.value || "General", 80),
              notes: sanitizeText(notesIn.value, 1_000),
              passwordSalt: salt,
              passwordHash: hash,
              recoveryCodeHash: recoveryHash,
              createdAt: existing?.createdAt || now,
              updatedAt: now,
              lastLoginAt: existing?.lastLoginAt ?? null,
            };
            const idx = state.users.findIndex((u) => u.id === record.id);
            if (idx >= 0) state.users[idx] = record;
            else state.users.push(record);
            const action = !existing ? "CREATE" : existing.role !== role ? "ROLE_CHANGE" : "UPDATE";
            logAudit(session.email, session.role, action, "admin_user", record.id, `${action}: ${email} (${roleLabel(role)}, ${status})`);
            closeModal();
            render();
            if (generatedCode) showRecoveryCodeOnce(generatedCode);
            else toast(`Saved account ${email}.`);
          },
        }),
      ]
    );
  }

  function confirmDeleteUser(user) {
    openModal(
      "Remove Account",
      [el("p", { style: "margin:0;", text: `Remove "${user.fullName}" (${user.email})?` })],
      [
        el("button", { className: "btn", text: "Cancel", onClick: closeModal }),
        el("button", {
          className: "btn danger",
          text: "Remove",
          onClick: () => {
            const needed = ["SUPER_ADMIN", "ADMIN"].includes(user.role) ? "MANAGE_ADMINS" : "MANAGE_USERS";
            if (!hasPermission(session.role, needed)) {
              logAudit(session.email, session.role, "DENIED", "admin_user", user.id, `Missing ${needed}`);
              closeModal();
              return toast("Permission denied.", true);
            }
            if (user.id === session.userId) {
              closeModal();
              return toast("Cannot delete the signed-in account.", true);
            }
            if (user.role === "SUPER_ADMIN" && countActiveSuperAdmins() <= 1) {
              closeModal();
              return toast("Cannot delete the last active Super Administrator.", true);
            }
            state.users = state.users.filter((u) => u.id !== user.id);
            logAudit(session.email, session.role, "DELETE", "admin_user", user.id, `Removed account ${user.email}.`);
            closeModal();
            toast(`Removed ${user.email}.`);
            render();
          },
        }),
      ]
    );
  }

  function renderSettingsSyncTab() {
    const canSettings = hasPermission(session.role, "MANAGE_SETTINGS");
    const canBackups = hasPermission(session.role, "MANAGE_BACKUPS");

    const settingsCard = el("div", { className: "card" }, [
      el("h3", { style: "margin:0 0 12px;", text: "Application Settings & Feature Flags" }),
      ...state.settings
        .filter((s) => s.key !== "backup.last_export_at")
        .map((s) => {
          const isBool = s.value === "true" || s.value === "false";
          let control;
          if (isBool) {
            const chk = el("input", {
              type: "checkbox",
              checked: s.value === "true",
              disabled: !canSettings,
              onChange: (ev) => updateSettingValue(s.key, ev.target.checked ? "true" : "false"),
            });
            control = el("label", { style: "display:flex; align-items:center; gap:8px; font-size:13px;" }, [
              chk,
              s.value === "true" ? "Enabled" : "Disabled",
            ]);
          } else {
            const inp = el("input", {
              type: s.key === "sync.endpoint_url" ? "url" : "text",
              value: s.value,
              disabled: !canSettings,
              style: "flex:1;",
            });
            control = el("div", { className: "pill-row", style: "width:100%;" }, [
              inp,
              canSettings
                ? el("button", {
                    className: "btn sm",
                    text: "Save",
                    onClick: () => updateSettingValue(s.key, inp.value),
                  })
                : null,
            ]);
          }
          return el("div", { className: "field", style: "padding-bottom:10px; border-bottom:1px solid var(--border);" }, [
            el("label", { text: `${s.label} (${s.category})` }),
            s.description ? el("small", { style: "color:var(--muted);", text: s.description }) : null,
            control,
          ]);
        }),
    ]);

    const fileInput = el("input", {
      type: "file",
      accept: "application/json,.json",
      style: "display:none;",
      onChange: async (ev) => {
        const file = ev.target.files?.[0];
        if (!file) return;
        try {
          const text = await file.text();
          const summary = applyImportedBundle(text);
          toast(summary);
          render();
        } catch (err) {
          toast(err.message || "Invalid backup bundle.", true);
        } finally {
          fileInput.value = "";
        }
      },
    });

    const endpointSetting = state.settings.find((s) => s.key === "sync.endpoint_url");
    const endpointUrl = endpointSetting ? endpointSetting.value.trim() : "";

    const backupCard = el("div", { className: "card" }, [
      el("h3", { style: "margin:0 0 8px;", text: "Backup Bundles & Android Sync" }),
      el("p", {
        style: "margin:0 0 12px; font-size:13px; color:var(--muted);",
        text: "Exported bundles use schema 'coap-ecosystem-bundle-v1' and automatically strip password hashes, salts, and recovery codes. Import this file inside the Android Admin Control Panel (Settings & Sync) to keep both platforms aligned.",
      }),
      fileInput,
      el("div", { className: "pill-row" }, [
        canBackups
          ? el("button", { className: "btn gold", text: "Export JSON Bundle", onClick: handleExportBundle })
          : null,
        canBackups
          ? el("button", { className: "btn", text: "Import JSON File", onClick: () => fileInput.click() })
          : null,
        canBackups
          ? el("button", { className: "btn", text: "Paste JSON Bundle", onClick: openPasteImportModal })
          : null,
      ]),
      el("div", { style: "margin-top:16px; padding-top:14px; border-top:1px solid var(--border);" }, [
        el("h4", { style: "margin:0 0 6px;", text: "Optional Custom HTTPS Sync Endpoint" }),
        el("p", {
          style: "margin:0 0 10px; font-size:12px; color:var(--muted);",
          text: endpointUrl
            ? `Configured endpoint: ${endpointUrl}`
            : "No remote endpoint configured. Real-time cloud sync requires hosting an HTTPS API supporting coap-ecosystem-bundle-v1 or approving Firebase Firestore in AI Studio.",
        }),
        endpointUrl && canBackups
          ? el("div", { className: "pill-row" }, [
              el("button", {
                className: "btn primary sm",
                disabled: ui.syncBusy,
                text: "Push Bundle to Endpoint",
                onClick: () => handleRemoteSync("push", endpointUrl),
              }),
              el("button", {
                className: "btn sm",
                disabled: ui.syncBusy,
                text: "Pull Bundle from Endpoint",
                onClick: () => handleRemoteSync("pull", endpointUrl),
              }),
            ])
          : null,
      ]),
    ]);

    const updateEndpointIn = el("input", {
      type: "url",
      placeholder: "https://github.com/CHIG-TECH/CI/releases/latest/download/update-manifest.json",
      value: getSettingVal("update.endpoint_url", "https://github.com/CHIG-TECH/CI/releases/latest/download/update-manifest.json"),
    });
    const updateMinVerIn = el("input", {
      type: "number",
      min: "1",
      step: "1",
      value: getSettingVal("update.mandatory_min_version", "1"),
    });
    const updateIntervalIn = el("input", {
      type: "number",
      min: "1",
      max: "168",
      value: getSettingVal("update.check_interval_hours", "12"),
    });
    const updateAnnTitleIn = el("input", {
      type: "text",
      placeholder: "Optional update banner title",
      value: getSettingVal("update.announcement_title", ""),
    });
    const updateAnnBodyIn = el("textarea", {
      rows: "2",
      placeholder: "Optional message shown to Android users regarding releases",
      value: getSettingVal("update.announcement_body", ""),
    });
    const updateEnabledCheck = el("input", {
      type: "checkbox",
      checked: getSettingVal("update.enabled", "true") !== "false",
    });
    const updateForceCheck = el("input", {
      type: "checkbox",
      checked: getSettingVal("update.force_mandatory", "false") === "true",
    });
    const updateWifiCheck = el("input", {
      type: "checkbox",
      checked: getSettingVal("update.wifi_only", "false") === "true",
    });

    const updatesCard = el("div", { className: "card" }, [
      el("h3", { text: "Android App Updates & Release Policy" }),
      el("p", {
        className: "muted",
        text: "Controls the in-app updater across Android devices using the same coap-ecosystem-bundle-v1 settings. Signing keys are strictly managed via GitHub Actions Secrets — never stored here.",
      }),
      el("label", { style: "display:flex; gap:8px; align-items:center; margin:6px 0;" }, [
        updateEnabledCheck,
        el("span", { text: "Enable automatic update checks (offline usage is never blocked)" }),
      ]),
      el("label", { style: "display:flex; gap:8px; align-items:center; margin:6px 0;" }, [
        updateForceCheck,
        el("span", { text: "Force mandatory update prompt when a newer compatible APK exists" }),
      ]),
      el("label", { style: "display:flex; gap:8px; align-items:center; margin:6px 0;" }, [
        updateWifiCheck,
        el("span", { text: "Restrict periodic background checks to Wi-Fi" }),
      ]),
      el("div", { className: "field" }, [el("label", { text: "Central Update Manifest URL (HTTPS)" }), updateEndpointIn]),
      el("div", { className: "field" }, [el("label", { text: "Minimum Mandatory versionCode" }), updateMinVerIn]),
      el("div", { className: "field" }, [el("label", { text: "Periodic Check Interval (Hours, 1–168)" }), updateIntervalIn]),
      el("div", { className: "field" }, [el("label", { text: "Update Announcement Title" }), updateAnnTitleIn]),
      el("div", { className: "field" }, [el("label", { text: "Update Announcement Message" }), updateAnnBodyIn]),
      hasPermission(session.role, "MANAGE_SETTINGS") ? el("button", {
        className: "btn primary",
        type: "button",
        text: "Save App Update Policy",
        onClick: () => {
          const url = updateEndpointIn.value.trim();
          if (url && !/^https:\/\//i.test(url)) {
            return toast("Update endpoint must start with https://", true);
          }
          const minVer = Math.max(1, parseInt(updateMinVerIn.value || "1", 10) || 1);
          const interval = Math.min(168, Math.max(1, parseInt(updateIntervalIn.value || "12", 10) || 12));
          upsertSettingRaw("update.enabled", updateEnabledCheck.checked ? "true" : "false", "Updates", "Enable Automatic App Update Checks", "Checks official HTTPS release endpoint when online.");
          upsertSettingRaw("update.endpoint_url", url, "Updates", "Central Update Manifest URL (HTTPS)", "Official HTTPS update-manifest.json URL.");
          upsertSettingRaw("update.force_mandatory", updateForceCheck.checked ? "true" : "false", "Updates", "Force Mandatory Update Prompt", "Disables optional dismissal.");
          upsertSettingRaw("update.wifi_only", updateWifiCheck.checked ? "true" : "false", "Updates", "Wi-Fi Only Periodic Update Checks", "Restrict background checks to Wi-Fi.");
          upsertSettingRaw("update.mandatory_min_version", String(minVer), "Updates", "Minimum Mandatory versionCode", "Installed apps below this code must update.");
          upsertSettingRaw("update.check_interval_hours", String(interval), "Updates", "Periodic Update Check Interval (Hours)", "Background check frequency.");
          upsertSettingRaw("update.announcement_title", sanitizeText(updateAnnTitleIn.value, 120), "Updates", "Update Announcement Title", "Headline on update notices.");
          upsertSettingRaw("update.announcement_body", sanitizeText(updateAnnBodyIn.value, 500), "Updates", "Update Announcement Message", "Message on update notices.");
          logAudit(session.email, session.role, "UPDATE", "app_update_policy", `min=${minVer}`, `Updated Android update policy (mandatory=${updateForceCheck.checked}, interval=${interval}h).`);
          toast("Saved Android app update policy.");
          render();
        },
      }) : el("p", { className: "muted", text: "Read-only: Administrator permissions required to edit update policy." }),
    ]);

    return el("div", { style: "display:flex; flex-direction:column; gap:16px;" }, [settingsCard, updatesCard, backupCard]);
  }

  function updateSettingValue(key, rawValue) {
    if (!hasPermission(session.role, "MANAGE_SETTINGS")) {
      logAudit(session.email, session.role, "DENIED", "admin_setting", key, "Missing MANAGE_SETTINGS.");
      return toast("Permission denied.", true);
    }
    if (key === "sync.endpoint_url" && !isSafeExternalUrl(rawValue)) {
      return toast("Sync endpoint must start with https:// or http://.", true);
    }
    const target = state.settings.find((s) => s.key === key);
    if (!target) return;
    target.value = sanitizeText(rawValue, 2_000);
    target.updatedBy = session.email;
    target.updatedAt = Date.now();
    logAudit(session.email, session.role, "UPDATE", "admin_setting", key, `Updated setting ${key}.`);
    toast(`Updated ${target.label}.`);
    render();
  }

  async function handleExportBundle() {
    if (!hasPermission(session.role, "MANAGE_BACKUPS")) {
      logAudit(session.email, session.role, "DENIED", "backup", "export", "Missing MANAGE_BACKUPS.");
      return toast("Permission denied.", true);
    }
    const json = await buildExportBundleJson();
    const now = Date.now();
    const lastSetting = state.settings.find((s) => s.key === "backup.last_export_at");
    if (lastSetting) {
      lastSetting.value = String(now);
      lastSetting.updatedBy = session.email;
      lastSetting.updatedAt = now;
    }
    logAudit(session.email, session.role, "BACKUP_EXPORT", "backup", "bundle_v1", "Exported sanitized ecosystem bundle.");
    const blob = new Blob([json], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `coap-ecosystem-bundle-${new Date(now).toISOString().slice(0, 10)}.json`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    toast("Exported sanitized coap-ecosystem-bundle-v1 JSON file.");
    render();
  }

  function openPasteImportModal() {
    const area = el("textarea", {
      rows: "10",
      placeholder: '{"schema":"coap-ecosystem-bundle-v1", ...}',
      style: "font-family:ui-monospace, monospace; font-size:12px;",
    });
    openModal(
      "Import JSON Bundle",
      [el("div", { className: "field" }, [el("label", { text: "Paste exported JSON bundle" }), area])],
      [
        el("button", { className: "btn", text: "Cancel", onClick: closeModal }),
        el("button", {
          className: "btn primary",
          text: "Import Bundle",
          onClick: () => {
            try {
              const summary = applyImportedBundle(area.value);
              closeModal();
              toast(summary);
              render();
            } catch (err) {
              toast(err.message || "Invalid bundle JSON.", true);
            }
          },
        }),
      ]
    );
  }

  async function handleRemoteSync(direction, endpointUrl) {
    if (!isSafeExternalUrl(endpointUrl) || !endpointUrl.startsWith("https://")) {
      return toast("Remote sync requires an https:// endpoint URL.", true);
    }
    ui.syncBusy = true;
    render();
    try {
      if (direction === "push") {
        const json = await buildExportBundleJson();
        const res = await fetch(endpointUrl, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: json,
        });
        if (!res.ok) throw new Error(`Server returned HTTP ${res.status}.`);
        logAudit(session.email, session.role, "SYNC_PUSH", "sync", endpointUrl, "Pushed bundle to remote HTTPS endpoint.");
        toast("Pushed bundle to remote endpoint.");
      } else {
        const res = await fetch(endpointUrl, { headers: { Accept: "application/json" } });
        if (!res.ok) throw new Error(`Server returned HTTP ${res.status}.`);
        const text = await res.text();
        const summary = applyImportedBundle(text);
        toast(summary);
      }
    } catch (err) {
      logAudit(session.email, session.role, "DENIED", "sync", endpointUrl, `Remote ${direction} failed: ${err.message}`);
      toast(`Sync ${direction} failed: ${err.message}`, true);
    } finally {
      ui.syncBusy = false;
      render();
    }
  }

  function renderAuditLogsTab() {
    if (!hasPermission(session.role, "VIEW_AUDIT_LOGS")) {
      return el("div", { className: "card" }, [
        el("div", { className: "notice err", text: "Your role does not have permission to view security audit logs." }),
      ]);
    }
    const actions = ["ALL", ...new Set(state.auditLogs.map((l) => l.action))];
    const logs = state.auditLogs.filter((l) => ui.auditFilter === "ALL" || l.action === ui.auditFilter);
    return el("div", { style: "display:flex; flex-direction:column; gap:16px;" }, [
      el("div", { className: "card" }, [
        el(
          "div",
          { className: "pill-row" },
          actions.map((a) =>
            el("button", {
              className: `chip${ui.auditFilter === a ? " active" : ""}`,
              text: a,
              onClick: () => {
                ui.auditFilter = a;
                render();
              },
            })
          )
        ),
      ]),
      el("div", { className: "card" }, [
        el("h3", { style: "margin:0 0 10px;", text: `Append-Only Security & Activity Logs (${logs.length})` }),
        logs.length === 0
          ? el("p", { style: "color:var(--muted); margin:0;", text: "No matching audit records." })
          : el(
              "div",
              { className: "table-wrap" },
              el("table", {}, [
                el("thead", {}, [
                  el("tr", {}, [
                    el("th", { text: "Action" }),
                    el("th", { text: "Actor" }),
                    el("th", { text: "Target" }),
                    el("th", { text: "Summary" }),
                    el("th", { text: "Timestamp" }),
                  ]),
                ]),
                el(
                  "tbody",
                  {},
                  logs.map((l) =>
                    el("tr", {}, [
                      el("td", {}, [el("span", { className: `badge${l.action === "DENIED" ? " err" : ""}`, text: l.action })]),
                      el("td", {}, [
                        el("div", { text: l.actorEmail }),
                        el("small", { style: "color:var(--muted);", text: l.actorRole }),
                      ]),
                      el("td", { text: `${l.entityType}: ${l.entityId}` }),
                      el("td", { text: l.summary }),
                      el("td", { text: formatDateTime(l.timestamp) }),
                    ])
                  )
                ),
              ])
            ),
      ]),
    ]);
  }

  function renderLanguagesTab() {
    const canManage = hasPermission(session.role, "MANAGE_SETTINGS");
    const allLangs = getAllLanguages();
    const defaultCode = (getSettingVal(I18N_KEY_DEFAULT, "en") || "en").toLowerCase();
    if (!allLangs.some((l) => l.code === ui.langEditCode)) ui.langEditCode = getActiveLangCode();
    const selectedLang = allLangs.find((l) => l.code === ui.langEditCode) || allLangs[0];
    const overrides = getOverrides(selectedLang.code);

    const openAddLangModal = () => {
      const codeIn = el("input", { type: "text", placeholder: "yo, am, so, ps" });
      const displayIn = el("input", { type: "text", placeholder: "Yoruba" });
      const nativeIn = el("input", { type: "text", placeholder: "Yorùbá" });
      const rtlCheck = el("input", { type: "checkbox" });
      openModal(t("admin.add_language"), [
        el("div", { className: "field" }, [el("label", { text: "ISO Code" }), codeIn]),
        el("div", { className: "field" }, [el("label", { text: "Language Name" }), displayIn]),
        el("div", { className: "field" }, [el("label", { text: "Native Name" }), nativeIn]),
        el("label", { style: "display:flex; gap:8px; align-items:center;" }, [rtlCheck, el("span", { text: "Right-to-Left (RTL)" })]),
      ], [
        el("button", { className: "btn", type: "button", text: t("common.cancel"), onClick: closeModal }),
        el("button", {
          className: "btn primary",
          type: "button",
          text: t("common.save"),
          onClick: () => {
            const code = codeIn.value.trim().toLowerCase();
            if (!/^[a-z]{2,8}(-[a-z]{2,4})?$/.test(code)) return toast("Enter a valid ISO code.", true);
            if (BUILTIN_LANGUAGES.some((b) => b.code === code)) return toast("Built-in language already exists.", true);
            const displayName = sanitizeText(displayIn.value, 60);
            if (displayName.length < 2) return toast("Enter a valid language name.", true);
            const customOnly = getAllLanguages().filter((l) => !l.isBuiltIn && l.code !== code);
            customOnly.push({ code, displayName, nativeName: sanitizeText(nativeIn.value || displayName, 60), isRtl: rtlCheck.checked });
            upsertSettingRaw(I18N_KEY_CUSTOM, JSON.stringify(customOnly), "Localization", "Custom Languages", "Admin-added languages.");
            logAudit(session.email, session.role, "CREATE", "i18n_language", code, `Added custom language ${displayName} (${code}).`);
            closeModal();
            toast(`Added ${displayName}.`);
            render();
          },
        }),
      ]);
    };

    const headerCard = el("div", { className: "card" }, [
      el("div", { className: "row-between" }, [
        el("div", {}, [
          el("h3", { style: "margin:0;", text: t("admin.languages") }),
          el("div", { style: "font-size:12px; color:var(--muted);", text: `${allLangs.length} · ${t("admin.default_language")}: ${defaultCode.toUpperCase()}` }),
        ]),
        canManage ? el("button", { className: "btn primary sm", type: "button", text: `+ ${t("admin.add_language")}`, onClick: openAddLangModal }) : null,
      ]),
    ]);

    const langCards = el("div", { className: "stats-grid" }, allLangs.map((lang) => {
      const pct = langCompleteness(lang.code);
      const isDef = lang.code === defaultCode;
      return el("div", { className: "stat-card", style: lang.code === selectedLang.code ? "border-color:var(--teal);" : "" }, [
        el("div", { className: "row-between" }, [
          el("strong", { text: `${lang.nativeName} (${lang.code.toUpperCase()})` }),
          el("div", { className: "pill-row" }, [
            lang.isRtl ? el("span", { className: "badge rev", text: "RTL" }) : null,
            isDef ? el("span", { className: "badge pub", text: "Default" }) : null,
          ]),
        ]),
        el("div", { className: "label", text: `${lang.displayName} · ${t("admin.completeness")}: ${pct}%` }),
        el("div", { className: "progress-bar" }, [el("div", { className: "progress-fill", style: `width:${pct}%;` })]),
        el("div", { className: "pill-row", style: "margin-top:8px;" }, [
          el("button", { className: "btn sm", type: "button", text: t("common.edit"), onClick: () => { ui.langEditCode = lang.code; render(); } }),
          canManage && !isDef ? el("button", {
            className: "btn sm",
            type: "button",
            text: t("admin.set_default"),
            onClick: () => {
              upsertSettingRaw(I18N_KEY_DEFAULT, lang.code, "Localization", "Default Language", "Default app language.");
              logAudit(session.email, session.role, "UPDATE", "i18n_default", lang.code, `Set default language to ${lang.code}.`);
              toast(`Default language set to ${lang.code.toUpperCase()}.`);
              render();
            },
          }) : null,
          canManage && !lang.isBuiltIn && !isDef ? el("button", {
            className: "btn danger sm",
            type: "button",
            text: t("common.delete"),
            onClick: () => {
              const remaining = getAllLanguages().filter((l) => !l.isBuiltIn && l.code !== lang.code);
              upsertSettingRaw(I18N_KEY_CUSTOM, JSON.stringify(remaining), "Localization", "Custom Languages", "Admin-added languages.");
              logAudit(session.email, session.role, "DELETE", "i18n_language", lang.code, `Removed custom language ${lang.code}.`);
              toast(`Removed ${lang.displayName}.`);
              render();
            },
          }) : null,
        ]),
      ]);
    }));

    const searchIn = el("input", { type: "text", placeholder: "Search keys...", value: ui.langSearch, onInput: (ev) => { ui.langSearch = ev.target.value; render(); } });
    const keys = Object.keys(TRANSLATIONS.en).filter((k) => {
      const ov = overrides[k];
      const bi = (TRANSLATIONS[selectedLang.code] || {})[k];
      const matchesFilter = ui.langFilter === "ALL" ||
        (ui.langFilter === "UNTRANSLATED" && !ov && !bi) ||
        (ui.langFilter === "CUSTOMIZED" && Boolean(ov));
      const q = ui.langSearch.trim().toLowerCase();
      return matchesFilter && (!q || k.toLowerCase().includes(q) || TRANSLATIONS.en[k].toLowerCase().includes(q));
    });

    const editorCard = el("div", { className: "card" }, [
      el("div", { className: "row-between", style: "margin-bottom:10px;" }, [
        el("h3", { style: "margin:0;", text: `${selectedLang.displayName} (${selectedLang.code.toUpperCase()})` }),
        el("div", { className: "pill-row" }, [
          ["ALL", t("admin.filter_all")],
          ["UNTRANSLATED", t("admin.filter_untranslated")],
          ["CUSTOMIZED", t("admin.filter_overridden")],
        ].map(([k, lbl]) => el("button", {
          className: `chip${ui.langFilter === k ? " active" : ""}`,
          type: "button",
          text: lbl,
          onClick: () => { ui.langFilter = k; render(); },
        }))),
      ]),
      el("div", { className: "field" }, [searchIn]),
      el("div", { className: "table-wrap" }, [
        el("table", {}, [
          el("thead", {}, [el("tr", {}, [el("th", { text: "Key" }), el("th", { text: "EN" }), el("th", { text: selectedLang.code.toUpperCase() }), el("th", { text: "" })])]),
          el("tbody", {}, keys.map((k) => {
            const valIn = el("input", { type: "text", value: overrides[k] || (TRANSLATIONS[selectedLang.code] || {})[k] || "" });
            return el("tr", {}, [
              el("td", { text: k }),
              el("td", { text: TRANSLATIONS.en[k] }),
              el("td", {}, [valIn]),
              el("td", {}, [canManage ? el("button", {
                className: "btn primary sm",
                type: "button",
                text: t("admin.publish_translations"),
                onClick: () => {
                  const next = { ...getOverrides(selectedLang.code) };
                  const clean = valIn.value.trim();
                  if (!clean) delete next[k]; else next[k] = clean;
                  upsertSettingRaw(I18N_OVERRIDE_PREFIX + selectedLang.code, JSON.stringify(next), "Localization", `Translations (${selectedLang.code.toUpperCase()})`, "Published translation overrides.");
                  logAudit(session.email, session.role, "PUBLISH", "i18n_override", `${selectedLang.code}:${k}`, `Updated translation ${k} (${selectedLang.code}).`);
                  toast(`Published ${k}.`);
                  render();
                },
              }) : null]),
            ]);
          })),
        ]),
      ]),
    ]);

    const protectedGlossary = [
      ["Allāh", "اللّٰه", "Allāh (Mulungu M’modzi)", "Surah Al-Ikhlas (112:1-4)"],
      ["Tawheed", "التَّوْحِيد", "Tawheed", "Core Islamic Creed (112)"],
      ["Qur’an", "القُرْآن الكَرِيم", "Qur’an", "Surah Al-Hijr (15:9) — never altered"],
      ["Sunnah", "السُّنَّة", "Sunnah", "Sahih al-Bukhari & Muslim"],
      ["Hadith", "الحَدِيث", "Hadith", "Preserve source & grading"],
      ["Salah", "الصَّلَاة", "Salah (Swalah)", "Five Pillars (Sahih Muslim 16)"],
      ["Zakah", "الزَّكَاة", "Zakah", "Surah At-Tawbah (9:60)"],
      ["Sawm", "الصَّوْم", "Sawm (Kusala)", "Surah Al-Baqarah (2:183)"],
      ["Hajj", "الحَجّ", "Hajj", "Surah Ali ‘Imran (3:97)"],
      ["Da’wah", "الدَّعْوَة", "Da’wah", "Surah An-Nahl (16:125)"],
      ["Hidayah", "الهِدَايَة", "Hidayah (Chitsogozo)", "Surah Al-Fatihah (1:6)"],
      ["Iman", "الإِيمَان", "Iman (Chikhulupiriro)", "Hadith Jibril (Sahih Muslim 8)"],
      ["Islam", "الإِسْلَام", "Islam (Chisilamu)", "Surah Ali ‘Imran (3:19)"],
      ["Muslim", "مُسْلِم", "Musilamu", "Core Islamic Terminology"],
      ["Shahadah", "الشَّهَادَة", "Shahadah", "First Pillar (Sahih al-Bukhari 8)"],
    ];

    const glossaryCard = el("div", { className: "card" }, [
      el("h3", { text: "Protected Islamic Terminology Glossary (15 Core Terms)" }),
      el("p", {
        className: "muted",
        text: "Canonical Arabic script is locked and preserved across translations. Scholarly review is required before publishing changes affecting Islamic terminology.",
      }),
      el("div", { className: "table-wrap" }, [
        el("table", {}, [
          el("thead", {}, [el("tr", {}, [
            el("th", { text: "English" }),
            el("th", { text: "Canonical Arabic" }),
            el("th", { text: "Chichewa (Nyanja)" }),
            el("th", { text: "Source Verification" }),
          ])]),
          el("tbody", {}, protectedGlossary.map(([enTerm, arTerm, nyTerm, src]) =>
            el("tr", {}, [
              el("td", { text: enTerm }),
              el("td", { text: arTerm, dir: "rtl", style: "font-size:1.05rem; font-weight:600;" }),
              el("td", { text: nyTerm }),
              el("td", { text: src }),
            ])
          )),
        ]),
      ]),
    ]);

    const providerSelect = el("select", {}, [
      ["GOOGLE_CLOUD_TRANSLATE", "Google Cloud Translation API"],
      ["MICROSOFT_TRANSLATOR", "Microsoft Translator"],
      ["FIREBASE_AI_ASSIST", "COAP AI Assist (Firebase AI Logic)"],
      ["INTERNAL_DB", "Internal Approved Database"],
    ].map(([val, lbl]) => el("option", {
      value: val,
      text: lbl,
      selected: (getSettingVal("i18n.provider.primary", "GOOGLE_CLOUD_TRANSLATE") === val),
    })));
    const proxyIn = el("input", {
      type: "url",
      placeholder: "https://your-backend-proxy.example.com/translate",
      value: getSettingVal("i18n.provider.backend_proxy_url", ""),
    });
    const quotaIn = el("input", {
      type: "number",
      min: "1000",
      step: "1000",
      value: getSettingVal("i18n.provider.monthly_quota", "500000"),
    });
    const scholarCheck = el("input", {
      type: "checkbox",
      checked: getSettingVal("i18n.provider.require_scholar_approval", "true") !== "false",
    });

    const providerCard = el("div", { className: "card" }, [
      el("h3", { text: "AI Translation Providers & Quota" }),
      el("p", {
        className: "muted",
        text: "API keys are never stored in browser or APK code. Configure your secure backend proxy URL so Google Cloud Translation or Microsoft Translator keys stay strictly server-side.",
      }),
      el("div", { className: "field" }, [el("label", { text: "Primary Provider" }), providerSelect]),
      el("div", { className: "field" }, [el("label", { text: "Backend Translation Proxy URL (Optional)" }), proxyIn]),
      el("div", { className: "field" }, [el("label", { text: "Monthly Character Quota" }), quotaIn]),
      el("label", { style: "display:flex; gap:8px; align-items:center; margin:8px 0;" }, [
        scholarCheck,
        el("span", { text: "Require scholar approval for Islamic terminology" }),
      ]),
      canManage ? el("button", {
        className: "btn primary",
        type: "button",
        text: "Save Provider Settings",
        onClick: () => {
          const cleanUrl = proxyIn.value.trim();
          if (cleanUrl && !/^https:\/\//i.test(cleanUrl)) {
            return toast("Proxy URL must start with https://", true);
          }
          const cleanQuota = Math.max(1000, parseInt(quotaIn.value || "500000", 10) || 500000);
          upsertSettingRaw("i18n.provider.primary", providerSelect.value, "Localization", "Primary Translation Provider", "Active AI translation provider.");
          upsertSettingRaw("i18n.provider.backend_proxy_url", cleanUrl, "Localization", "Translation Backend Proxy URL", "Server-side proxy URL (no API secrets stored in clients).");
          upsertSettingRaw("i18n.provider.monthly_quota", String(cleanQuota), "Localization", "Monthly Translation Quota", "Maximum characters per month.");
          upsertSettingRaw("i18n.provider.require_scholar_approval", scholarCheck.checked ? "true" : "false", "Localization", "Require Scholar Approval", "Hold Islamic terminology edits for scholarly review.");
          logAudit(session.email, session.role, "UPDATE", "i18n_provider", providerSelect.value, `Updated translation provider config (${providerSelect.value}, quota=${cleanQuota}).`);
          toast("Saved AI translation provider settings.");
          render();
        },
      }) : el("p", { className: "muted", text: "Read-only: Administrator permissions required to edit provider settings." }),
    ]);

    return el("div", { style: "display:flex; flex-direction:column; gap:16px;" }, [headerCard, langCards, editorCard, glossaryCard, providerCard]);
  }

  function renderMainShell() {
    const visibleTabs = allowedTabsForRole(session.role);
    if (!visibleTabs.some((tItem) => tItem.key === ui.activeTab)) {
      ui.activeTab = visibleTabs[0].key;
    }

    const scrim = el("div", {
      className: `sidebar-scrim${ui.sidebarOpen ? " open" : ""}`,
      onClick: () => {
        ui.sidebarOpen = false;
        render();
      },
    });

    const sidebar = el("aside", { className: `sidebar${ui.sidebarOpen ? " open" : ""}` }, [
      el("div", { className: "sidebar-brand" }, [
        el("img", { src: "coap-logo.png", alt: "COAP official logo" }),
        el("div", {}, [
          el("strong", { text: "COAP | DA’AWATUL-RUSUL" }),
          el("small", { text: roleLabel(session.role).toUpperCase() }),
        ]),
      ]),
      ...visibleTabs.map((tItem) =>
        el("button", {
          className: `nav-btn${ui.activeTab === tItem.key ? " active" : ""}`,
          type: "button",
          text: t(tItem.labelKey),
          onClick: () => {
            ui.activeTab = tItem.key;
            ui.sidebarOpen = false;
            render();
          },
        })
      ),
      el("div", { className: "sidebar-footer" }, [
        el("div", { text: session.fullName }),
        el("div", { style: "color:var(--gold);", text: roleLabel(session.role) }),
      ]),
    ]);

    const currentTabObj = visibleTabs.find((tItem) => tItem.key === ui.activeTab) || visibleTabs[0];
    const currentTitle = t(currentTabObj.labelKey);
    const topbar = el("header", { className: "topbar" }, [
      el("div", { className: "topbar-left" }, [
        el("button", {
          className: "menu-toggle",
          type: "button",
          text: t("common.menu"),
          onClick: () => {
            ui.sidebarOpen = !ui.sidebarOpen;
            render();
          },
        }),
        el("h2", { style: "margin:0; font-size:18px;", text: currentTitle }),
      ]),
      el("div", { className: "topbar-actions" }, [
        buildLanguageSelect((code) => setLanguageCode(code)),
        el("span", { className: "badge pub", text: roleLabel(session.role) }),
        el("button", {
          className: "btn sm",
          type: "button",
          text: state.theme === "dark" ? t("common.light") : t("common.dark"),
          onClick: toggleTheme,
        }),
        el("button", {
          className: "btn danger sm",
          type: "button",
          text: t("auth.logout"),
          onClick: () => {
            logAudit(session.email, session.role, "LOGOUT", "auth", session.userId, "Signed out.");
            session = null;
            render();
          },
        }),
      ]),
    ]);

    let tabBody;
    switch (ui.activeTab) {
      case "account":
        tabBody = renderAccountTab();
        break;
      case "content":
        tabBody = renderContentCmsTab();
        break;
      case "users":
        tabBody = renderUsersRbacTab();
        break;
      case "languages":
        tabBody = renderLanguagesTab();
        break;
      case "settings":
        tabBody = renderSettingsSyncTab();
        break;
      case "audit":
        tabBody = renderAuditLogsTab();
        break;
      default:
        tabBody = renderDashboardTab();
        break;
    }

    const mainCol = el("div", { className: "main-col" }, [
      topbar,
      el("main", { className: "content-area" }, [tabBody]),
    ]);

    return el("div", { className: "layout" }, [scrim, sidebar, mainCol]);
  }

  function render() {
    applyTheme();
    const app = document.getElementById("app");
    if (!app) return;
    app.replaceChildren(session ? renderMainShell() : renderAuthScreen());
  }

  document.addEventListener("DOMContentLoaded", render);
})();
