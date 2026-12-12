package com.archivemind.config;

import com.archivemind.domain.*;
import com.archivemind.repo.*;
import com.archivemind.service.SearchIndexService;
import com.archivemind.storage.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(prefix = "archivemind.demo", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final AppUserRepository userRepo;
    private final LanguageRepository languageRepo;
    private final CollectionRepository collectionRepo;
    private final ArtifactRepository artifactRepo;
    private final DigitalAssetRepository assetRepo;
    private final DocumentVersionRepository versionRepo;
    private final OCRResultRepository ocrRepo;
    private final ExtractedMetadataRepository metadataRepo;
    private final ProvenanceRecordRepository provenanceRepo;
    private final AcquisitionRecordRepository acquisitionRepo;
    private final PreservationTaskRepository taskRepo;
    private final IntegrityCheckRepository integrityRepo;
    private final RestorationTaskRepository restorationRepo;
    private final AccessPolicyRepository policyRepo;
    private final StorageService storage;
    private final SearchIndexService indexService;
    private final PasswordEncoder encoder;

    private final String adminUsername;
    private final String adminPassword;

    public DemoDataSeeder(AppUserRepository userRepo, LanguageRepository languageRepo,
                          CollectionRepository collectionRepo, ArtifactRepository artifactRepo,
                          DigitalAssetRepository assetRepo, DocumentVersionRepository versionRepo,
                          OCRResultRepository ocrRepo, ExtractedMetadataRepository metadataRepo,
                          ProvenanceRecordRepository provenanceRepo, AcquisitionRecordRepository acquisitionRepo,
                          PreservationTaskRepository taskRepo, IntegrityCheckRepository integrityRepo,
                          RestorationTaskRepository restorationRepo, AccessPolicyRepository policyRepo,
                          StorageService storage, SearchIndexService indexService, PasswordEncoder encoder,
                          @Value("${archivemind.demo.admin-username}") String adminUsername,
                          @Value("${archivemind.demo.admin-password}") String adminPassword) {
        this.userRepo = userRepo;
        this.languageRepo = languageRepo;
        this.collectionRepo = collectionRepo;
        this.artifactRepo = artifactRepo;
        this.assetRepo = assetRepo;
        this.versionRepo = versionRepo;
        this.ocrRepo = ocrRepo;
        this.metadataRepo = metadataRepo;
        this.provenanceRepo = provenanceRepo;
        this.acquisitionRepo = acquisitionRepo;
        this.taskRepo = taskRepo;
        this.integrityRepo = integrityRepo;
        this.restorationRepo = restorationRepo;
        this.policyRepo = policyRepo;
        this.storage = storage;
        this.indexService = indexService;
        this.encoder = encoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUsers();
        seedLanguages();
        if (collectionRepo.count() > 0) {
            log.info("ArchiveMind demo data already present; skipping collection seeding");
            return;
        }
        log.info("Seeding ArchiveMind demo collection...");
        seedCollectionsAndArtifacts();
    }

    private void seedUsers() {
        user("admin", adminUsername, adminPassword == null ? "ChangeMe!123" : adminPassword, "System Administrator", Enums.Role.ADMIN);
        user("curator", "curator", "Curator!123", "Head Curator", Enums.Role.CURATOR);
        user("archivist", "archivist", "Archive!123", "Senior Archivist", Enums.Role.ARCHIVIST);
        user("researcher", "researcher", "Research!123", "Visiting Researcher", Enums.Role.RESEARCHER);
        user("public", "public", "Public!123", "Public Visitor", Enums.Role.PUBLIC_VISITOR);
    }

    private void user(String username, String displayName, String password, String roleDisplay, Enums.Role role) {
        if (userRepo.existsByUsername(username)) return;
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setDisplayName(roleDisplay);
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        u.setEmail(username + "@archivemind.local");
        u.setEnabled(true);
        userRepo.save(u);
    }

    private void seedLanguages() {
        lang("en", "English", "Latin");
        lang("fr", "French", "Latin");
        lang("de", "German", "Latin");
        lang("it", "Italian", "Latin");
        lang("la", "Latin", "Latin");
        lang("el", "Greek", "Greek");
        lang("ar", "Arabic", "Arabic");
        lang("fa", "Persian", "Arabic");
        lang("syr", "Syriac", "Syriac");
        lang("sa", "Sanskrit", "Devanagari");
        lang("zh", "Chinese", "Han");
        lang("he", "Hebrew", "Hebrew");
    }

    private void lang(String code, String name, String script) {
        if (languageRepo.findByCode(code).isPresent()) return;
        Language l = new Language();
        l.setCode(code);
        l.setName(name);
        l.setScript(script);
        l.setRtl(List.of("ar", "fa", "syr", "he").contains(code));
        languageRepo.save(l);
    }

    private record Spec(String acc, String title, Enums.ArtifactType type, Collection collection,
                        String period, int y1, int y2, String lang, String origin, String culture,
                        String materials, String dims, Enums.SensitivityLevel sensitivity, boolean publicVisible,
                        String description) {}

    private void seedCollectionsAndArtifacts() {
        Collection silk = collection("SLK", "Silk Road Manuscripts",
                "Manuscripts, letters and scrolls documenting trade, faith and scholarship across Central Asia.",
                "MANUSCRIPTS", Enums.SensitivityLevel.PUBLIC, "Central Asia");
        Collection maps = collection("MAP", "Colonial Cartography",
                "Historical maps and surveys with restricted access due to culturally sensitive annotations.",
                "MAPS", Enums.SensitivityLevel.RESTRICTED, "Global");
        Collection coins = collection("NUM", "Ancient Numismatics",
                "Coins and currency used to trace trade networks, political authority and metallurgy.",
                "NUMISMATICS", Enums.SensitivityLevel.PUBLIC, "Eurasia");
        Collection photos = collection("PHO", "Photographic Memory",
                "Early photographic records of archaeological sites, caravans and everyday life.",
                "PHOTOGRAPHS", Enums.SensitivityLevel.PUBLIC, "Central Asia");
        Collection sacred = collection("SAC", "Sacred Texts and Liturgy",
                "Illuminated and liturgical manuscripts held under restricted access and provenance review.",
                "RARE_BOOKS", Enums.SensitivityLevel.RESTRICTED, "Middle East");
        Collection perform = collection("PER", "Performing Arts Archive",
                "Audio and moving-image documentation of endangered performance traditions.",
                "AUDIOVISUAL", Enums.SensitivityLevel.PUBLIC, "Asia");

        List<Spec> specs = List.of(
                new Spec("SLK-0001", "Nestorian Manuscript Fragment", Enums.ArtifactType.MANUSCRIPT, silk,
                        "9th century CE", 840, 880, "syr", "Turfan, Central Asia", "Nestorian Christian",
                        "Ink on parchment", "24 x 18 cm", Enums.SensitivityLevel.PUBLIC, true,
                        "Fragment of a liturgical manuscript written in Syriac script, recovered during early twentieth-century excavations in Turfan."),
                new Spec("SLK-0002", "Sogdian Trade Letter", Enums.ArtifactType.LETTER, silk,
                        "8th century CE", 700, 760, "fa", "Samarkand", "Sogdian merchant network",
                        "Ink on paper", "30 x 21 cm", Enums.SensitivityLevel.PUBLIC, true,
                        "Commercial correspondence describing the movement of silk, spices and silver along caravan routes."),
                new Spec("SLK-0003", "Buddhist Sutra Scroll", Enums.ArtifactType.MANUSCRIPT, silk,
                        "10th century CE", 920, 980, "sa", "Dunhuang", "Buddhist monastic",
                        "Ink on paper scroll", "420 x 26 cm", Enums.SensitivityLevel.PUBLIC, true,
                        "Partial sutra scroll with colophon giving the date of copying and the donor's name."),
                new Spec("MAP-0001", "Portolan Chart of the Levant", Enums.ArtifactType.MAP, maps,
                        "16th century CE", 1520, 1580, "it", "Venice", "Mediterranean cartography",
                        "Ink and pigment on vellum", "70 x 52 cm", Enums.SensitivityLevel.RESTRICTED, false,
                        "Nautical chart showing harbours and wind roses; annotations are considered culturally sensitive."),
                new Spec("MAP-0002", "Survey of Silk Road Routes", Enums.ArtifactType.MAP, maps,
                        "Late 19th century", 1880, 1895, "en", "London", "Colonial survey",
                        "Lithograph on linen", "90 x 64 cm", Enums.SensitivityLevel.PUBLIC, true,
                        "Printed route survey with caravan stations, water sources and elevation profiles."),
                new Spec("NUM-0001", "Silver Drachm of the Kushan Empire", Enums.ArtifactType.COIN, coins,
                        "2nd century CE", 140, 180, "el", "Bactria", "Kushan",
                        "Silver", "19 mm", Enums.SensitivityLevel.PUBLIC, true,
                        "Silver drachm depicting a standing ruler on the obverse and a deity on the reverse."),
                new Spec("NUM-0002", "Byzantine Gold Solidus", Enums.ArtifactType.COIN, coins,
                        "7th century CE", 620, 680, "el", "Constantinople", "Byzantine",
                        "Gold", "21 mm", Enums.SensitivityLevel.PUBLIC, true,
                        "Gold solidus with imperial portrait and cross-topped sceptre, used in long-distance trade."),
                new Spec("NUM-0003", "Tang Dynasty Cash Coin", Enums.ArtifactType.COIN, coins,
                        "8th century CE", 730, 780, "zh", "Chang'an", "Tang China",
                        "Bronze", "24 mm", Enums.SensitivityLevel.PUBLIC, true,
                        "Cast bronze cash coin with four-character legend, found along Central Asian trade corridors."),
                new Spec("PHO-0001", "Caravan at Samarkand, 1902", Enums.ArtifactType.PHOTOGRAPH, photos,
                        "1902", 1902, 1902, "en", "Samarkand", "Documentary photography",
                        "Gelatin silver print", "18 x 24 cm", Enums.SensitivityLevel.PUBLIC, true,
                        "Photograph of a camel caravan resting outside the city walls, taken by an expedition photographer."),
                new Spec("PHO-0002", "Excavation of Temple Site B", Enums.ArtifactType.PHOTOGRAPH, photos,
                        "1938", 1938, 1938, "en", "Merv", "Archaeological expedition",
                        "Gelatin silver print", "20 x 25 cm", Enums.SensitivityLevel.PUBLIC, true,
                        "Excavation trench with workers and recording grid, documenting stratigraphy before backfill."),
                new Spec("SAC-0001", "Illuminated Quran Folio", Enums.ArtifactType.MANUSCRIPT, sacred,
                        "15th century CE", 1380, 1440, "ar", "Herat", "Timurid",
                        "Ink, gold and lapis on paper", "35 x 25 cm", Enums.SensitivityLevel.CONFIDENTIAL, false,
                        "Illuminated folio with gold marginal ornament; access restricted pending full provenance review."),
                new Spec("SAC-0002", "Latin Psalter Leaf", Enums.ArtifactType.MANUSCRIPT, sacred,
                        "13th century CE", 1220, 1280, "la", "Northern France", "Cistercian",
                        "Ink and pigment on parchment", "30 x 22 cm", Enums.SensitivityLevel.RESTRICTED, false,
                        "Psalter leaf with decorated initial and marginal notes added by a later reader."),
                new Spec("PER-0001", "Field Recording: Uyghur Muqam", Enums.ArtifactType.AUDIO_RECORDING, perform,
                        "1974", 1974, 1974, "fa", "Kashgar", "Uyghur",
                        "Magnetic tape transfer", "48 min", Enums.SensitivityLevel.PUBLIC, true,
                        "Field recording of an ensemble performing a Muqam suite; digitized from quarter-inch tape."),
                new Spec("PER-0002", "Shadow Puppet Performance", Enums.ArtifactType.VIDEO_RECORDING, perform,
                        "1988", 1988, 1988, "zh", "Xi'an", "Shaanxi puppet theatre",
                        "U-matic video transfer", "62 min", Enums.SensitivityLevel.PUBLIC, true,
                        "Evening performance recorded for the archive; awaiting digitization of the second reel.")
        );

        Map<String, Artifact> artifacts = specs.stream().map(this::createArtifact)
                .collect(Collectors.toMap(Artifact::getAccessionNumber, Function.identity()));

        transcribe(artifacts.get("SLK-0001"), "AI_GENERATED");
        transcribe(artifacts.get("SLK-0002"), "AI_GENERATED");
        transcribe(artifacts.get("SLK-0003"), "HUMAN_VERIFIED");
        transcribe(artifacts.get("SAC-0002"), "HUMAN_CORRECTED");

        verifyProvenance(artifacts.get("SLK-0001"));
        verifyProvenance(artifacts.get("NUM-0002"));

        accessPolicy(artifacts.get("MAP-0001"), "RESEARCHER");
        accessPolicy(artifacts.get("SAC-0001"), "ARCHIVIST");

        createRestoration(artifacts.get("PHO-0002"), "Before treatment: surface dirt, edge tears and silvering.");
        createRestoration(artifacts.get("MAP-0002"), "Requested flattening and lining repair for rolled survey.");

        task(artifacts.get("PER-0002"), "Digitize second U-matic reel", Enums.PreservationTaskType.MIGRATION, Enums.Priority.HIGH);
        task(artifacts.get("SAC-0001"), "Complete provenance review before public release", Enums.PreservationTaskType.STORAGE_HEALTH, Enums.Priority.CRITICAL);

        log.info("ArchiveMind demo seed complete: {} artifacts", artifacts.size());
    }

    private Collection collection(String code, String name, String description, String category,
                                  Enums.SensitivityLevel sensitivity, String region) {
        Collection c = new Collection();
        c.setCode(code);
        c.setName(name);
        c.setDescription(description);
        c.setCategory(category);
        c.setSensitivity(sensitivity);
        c.setRegion(region);
        return collectionRepo.save(c);
    }

    private Artifact createArtifact(Spec s) {
        Artifact a = new Artifact();
        a.setAccessionNumber(s.acc());
        a.setTitle(s.title());
        a.setDescription(s.description());
        a.setArtifactType(s.type());
        a.setCollection(s.collection());
        a.setPeriodLabel(s.period());
        a.setPeriodStartYear(s.y1());
        a.setPeriodEndYear(s.y2());
        a.setLanguageCode(s.lang());
        a.setOriginPlace(s.origin());
        a.setCulture(s.culture());
        a.setMaterials(s.materials());
        a.setDimensions(s.dims());
        a.setSensitivity(s.sensitivity());
        a.setPublicVisible(s.publicVisible());
        a.setStatus("DIGITIZED");
        Artifact saved = artifactRepo.save(a);

        DigitalAsset scan = imageAsset(saved, "scan-" + s.acc() + ".png", s);
        version(scan, Enums.TranscriptStatus.NONE, "Digital surrogate generated for demo");
        acquisition(saved);
        provenance(saved, "SOURCE_DOCUMENT", "Accession documentation",
                "Acquisition file records the object's source and condition at intake.",
                "Registration Office", LocalDate.of(Math.max(s.y1(), 1900), 6, 1),
                Enums.VerificationStatus.DOCUMENTED, "archivist");
        integrity(scan);
        indexService.indexArtifact(saved);
        return saved;
    }

    private DigitalAsset imageAsset(Artifact a, String filename, Spec s) {
        byte[] png = renderSurrogate(s);
        StorageService.StoredObject obj = store(png, filename);
        DigitalAsset asset = new DigitalAsset();
        asset.setArtifact(a);
        asset.setOriginalName(filename);
        asset.setFileName(obj.storageKey().replace("/", "-") + "-" + filename);
        asset.setContentType("image/png");
        asset.setSizeBytes(obj.size());
        asset.setStorageKey(obj.storageKey());
        asset.setSha256(obj.sha256());
        asset.setKind(Enums.AssetKind.IMAGE);
        asset.setStatus(Enums.AssetStatus.PRESERVED);
        asset.setUploadedBy("archivist");
        asset.setMalwareScanStatus("NOT_CONFIGURED");
        asset.setNotes("Demo digital surrogate; not a preservation master.");
        return assetRepo.save(asset);
    }

    private void transcribe(Artifact a, String status) {
        String text = syntheticTranscription(a);
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        StorageService.StoredObject obj = store(bytes, "transcription-" + a.getAccessionNumber() + ".txt");
        DigitalAsset asset = new DigitalAsset();
        asset.setArtifact(a);
        asset.setOriginalName("transcription-" + a.getAccessionNumber() + ".txt");
        asset.setFileName(obj.storageKey().replace("/", "-") + "-transcription.txt");
        asset.setContentType("text/plain");
        asset.setSizeBytes(obj.size());
        asset.setStorageKey(obj.storageKey());
        asset.setSha256(obj.sha256());
        asset.setKind(Enums.AssetKind.DOCUMENT);
        asset.setStatus(Enums.AssetStatus.PRESERVED);
        asset.setUploadedBy("archivist");
        asset.setMalwareScanStatus("NOT_CONFIGURED");
        asset.setNotes("Synthetic demonstration transcription asset");
        DigitalAsset savedAsset = assetRepo.save(asset);

        Enums.TranscriptStatus ts = Enums.TranscriptStatus.valueOf(status);
        DocumentVersion v = version(savedAsset, ts, "Demo transcription version");

        OCRResult ocr = new OCRResult();
        ocr.setDocumentVersion(v);
        ocr.setEngine("seed-demo");
        ocr.setModelVersion("demo-transcription-v1");
        ocr.setLanguageCode(a.getLanguageCode());
        ocr.setRawText(text);
        ocr.setConfidence(ts == Enums.TranscriptStatus.HUMAN_VERIFIED ? 0.99 : 0.86);
        ocr.setHumanCorrected(ts == Enums.TranscriptStatus.HUMAN_CORRECTED);
        ocr.setProcessingMillis(0);
        ocr.setWarnings("SYNTHETIC demo transcription generated for demonstration. Not a scholarly edition. "
                + "AI output must never be treated as verified without human review.");
        ocr.setCreatedBy("seed");
        ocrRepo.save(ocr);

        metadata(v, "date", a.getPeriodLabel(), 0.82);
        metadata(v, "origin_place", a.getOriginPlace(), 0.78);
        metadata(v, "language", a.getLanguageCode(), 0.95);
        metadata(v, "material", a.getMaterials(), 0.71);
        metadata(v, "document_type", a.getArtifactType().name(), 0.88);

        indexService.indexDocument(a.getTitle() + " (demo transcription)", text,
                a.getLanguageCode(), a, savedAsset);

        provenance(a, "VERIFICATION", "Transcription review status: " + status,
                "DEMO ONLY — transcription state recorded for workflow demonstration; "
                        + "human verification of the physical object remains required.",
                ts == Enums.TranscriptStatus.HUMAN_VERIFIED ? "Archivist (demo)" : "Automated pipeline (demo)",
                LocalDate.now().minusDays(3), ts == Enums.TranscriptStatus.HUMAN_VERIFIED
                        ? Enums.VerificationStatus.VERIFIED : Enums.VerificationStatus.UNVERIFIED, "seed");
    }

    private DocumentVersion version(DigitalAsset asset, Enums.TranscriptStatus status, String notes) {
        DocumentVersion v = new DocumentVersion();
        v.setAsset(asset);
        v.setVersionNumber(1);
        v.setStorageKey(asset.getStorageKey());
        v.setSha256(asset.getSha256());
        v.setTranscriptStatus(status);
        v.setPageCount(1);
        v.setCreatedBy("archivist");
        v.setNotes(notes);
        return versionRepo.save(v);
    }

    private void metadata(DocumentVersion v, String key, String value, double confidence) {
        if (value == null) return;
        ExtractedMetadata m = new ExtractedMetadata();
        m.setDocumentVersion(v);
        m.setFieldKey(key);
        m.setFieldValue(value);
        m.setConfidence(confidence);
        m.setSource("AI");
        m.setVerified(v.getTranscriptStatus() == Enums.TranscriptStatus.HUMAN_VERIFIED);
        metadataRepo.save(m);
    }

    private void acquisition(Artifact a) {
        AcquisitionRecord r = new AcquisitionRecord();
        r.setArtifact(a);
        r.setAcquisitionType(Enums.AcquisitionType.TRANSFER);
        r.setSourceName("Regional Museum Partnership (demo)");
        r.setSourceContact("registrar@example.org");
        r.setAcquisitionDate(LocalDate.of(2019, 4, 12));
        r.setDocumentationRef("ACC-" + a.getAccessionNumber());
        r.setNotes("DEMO record. Transfer documentation retained in the accession file.");
        acquisitionRepo.save(r);
    }

    private void provenance(Artifact a, String type, String title, String description, String holder,
                            LocalDate date, Enums.VerificationStatus status, String actor) {
        ProvenanceRecord p = new ProvenanceRecord();
        p.setArtifact(a);
        p.setRecordType(Enums.ProvenanceRecordType.valueOf(type));
        p.setTitle(title);
        p.setDescription(description);
        p.setHolder(holder);
        p.setEventDate(date);
        p.setVerificationStatus(status);
        p.setCreatedBy(actor);
        provenanceRepo.save(p);
    }

    private void verifyProvenance(Artifact a) {
        provenanceRepo.findByArtifactIdOrderByEventDateAscIdAsc(a.getId()).stream()
                .filter(p -> p.getRecordType() == Enums.ProvenanceRecordType.SOURCE_DOCUMENT)
                .findFirst().ifPresent(p -> {
                    p.setVerificationStatus(Enums.VerificationStatus.VERIFIED);
                    provenanceRepo.save(p);
                });
    }

    private void integrity(DigitalAsset asset) {
        try {
            String actual = storage.sha256(asset.getStorageKey());
            IntegrityCheck c = new IntegrityCheck();
            c.setAsset(asset);
            c.setExpectedSha256(asset.getSha256());
            c.setActualSha256(actual);
            c.setAlgorithm("SHA-256");
            c.setPassed(actual.equalsIgnoreCase(asset.getSha256()));
            c.setCheckedBy("system");
            c.setNotes("Seed integrity verification");
            integrityRepo.save(c);
        } catch (IOException e) {
            log.warn("Could not verify seed asset {}: {}", asset.getId(), e.getMessage());
        }
    }

    private void accessPolicy(Artifact a, String role) {
        AccessPolicy p = new AccessPolicy();
        p.setArtifact(a);
        p.setPrincipalType(Enums.AccessPrincipalType.ROLE);
        p.setPrincipalName(role);
        p.setPermission(Enums.PermissionType.READ);
        p.setNotes("Demo access policy for restricted artifact");
        policyRepo.save(p);
    }

    private void createRestoration(Artifact a, String notes) {
        RestorationTask r = new RestorationTask();
        r.setArtifact(a);
        r.setNotes(notes);
        r.setStatus(Enums.RestorationStatus.REQUESTED);
        r.setRequestedBy("curator");
        restorationRepo.save(r);
    }

    private void task(Artifact a, String notes, Enums.PreservationTaskType type, Enums.Priority priority) {
        PreservationTask t = new PreservationTask();
        t.setArtifact(a);
        t.setTaskType(type);
        t.setStatus(Enums.TaskStatus.OPEN);
        t.setPriority(priority);
        t.setAssignedTo("archivist");
        t.setDueDate(LocalDate.now().plusDays(30));
        t.setNotes(notes);
        taskRepo.save(t);
    }

    private StorageService.StoredObject store(byte[] bytes, String name) {
        try {
            return storage.store(new ByteArrayInputStream(bytes), name);
        } catch (IOException e) {
            throw new IllegalStateException("Could not store demo asset " + name, e);
        }
    }

    private static String syntheticTranscription(Artifact a) {
        return String.join("\n",
                "[DEMO TRANSCRIPTION — SYNTHETIC CONTENT]",
                "",
                a.getTitle() + " (" + a.getAccessionNumber() + ")",
                "Origin: " + a.getOriginPlace() + "; period: " + a.getPeriodLabel()
                        + "; language: " + a.getLanguageCode() + ".",
                "",
                "This demonstration transcription describes the object and its context for interface testing.",
                "It is not a diplomatic edition, translation, or verification of the physical item.",
                "Materials: " + a.getMaterials() + ". Dimensions: " + a.getDimensions() + ".",
                "",
                "Key terms for search evaluation: caravan, manuscript, trade route, provenance, "
                        + a.getCulture() + ", " + a.getCollection().getName() + ".",
                "",
                "Human review is required before any transcription is marked verified.");
    }

    private static byte[] renderSurrogate(Spec s) {
        try {
            BufferedImage img = new BufferedImage(1200, 800, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0xF4ECD8));
            g.fillRect(0, 0, 1200, 800);
            g.setColor(new Color(0xC7B08A));
            for (int i = 0; i < 6; i++) {
                g.drawRect(40 + i * 8, 40 + i * 8, 1120 - i * 16, 720 - i * 16);
            }
            g.setColor(new Color(0x5B4636));
            g.setFont(new Font(Font.SERIF, Font.BOLD, 44));
            drawWrapped(g, s.title(), 90, 170, 1020, 54);
            g.setFont(new Font(Font.SERIF, Font.PLAIN, 28));
            g.setColor(new Color(0x6B5A46));
            drawWrapped(g, s.acc() + "  ·  " + s.type() + "  ·  " + s.period(), 90, 330, 1020, 38);
            drawWrapped(g, "Origin: " + s.origin() + "   ·   Language: " + s.lang(), 90, 390, 1020, 38);
            drawWrapped(g, s.materials() + "   ·   " + s.dims(), 90, 450, 1020, 38);
            g.setFont(new Font(Font.SERIF, Font.ITALIC, 24));
            g.setColor(new Color(0x8A7A64));
            drawWrapped(g, "DEMO DIGITAL SURROGATE — not a preservation master", 90, 620, 1020, 34);
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 20));
            g.setColor(new Color(0x9A8B74));
            g.drawString("ArchiveMind AI · accession " + s.acc(), 90, 720);
            g.dispose();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Could not render demo image", e);
        }
    }

    private static void drawWrapped(Graphics2D g, String text, int x, int y, int maxWidth, int lineHeight) {
        FontMetrics fm = g.getFontMetrics();
        StringBuilder line = new StringBuilder();
        int cy = y;
        for (String word : text.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && !line.isEmpty()) {
                g.drawString(line.toString(), x, cy);
                cy += lineHeight;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (!line.isEmpty()) g.drawString(line.toString(), x, cy);
    }
}
