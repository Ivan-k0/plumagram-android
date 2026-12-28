@file:Suppress("UnstableApiUsage", "AvoidApplyPluginMethod")

import androidx.baselineprofile.gradle.consumer.BaselineProfileConsumerExtension
import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.BuildConfigField
import com.android.build.api.variant.impl.VariantOutputImpl
import com.android.build.gradle.tasks.ExternalNativeBuildTask
import org.gradle.kotlin.dsl.support.uppercaseFirstChar
import tgx.gradle.*
import tgx.gradle.source.GitInformationSource
import tgx.gradle.task.*
import java.util.*

plugins {
  id("java-toolchain-convention")
  id(libs.plugins.android.application.get().pluginId)
  id("tgx-config")
  id("tgx-module")
}

val config = tgxConfig.config.get()
val generateBaselineProfile = tgxConfig.generateBaselineProfile.get()
val useLegacyNdk = tgxConfig.useLegacyNdk.get()
val appliedNdkVersion = if (useLegacyNdk) {
  config.build.legacyNdkVersion
} else {
  config.build.primaryNdkVersion
}
val ndkMinSdkVersion = appliedNdkVersion.ndkVersionToMinSdk()

val validateGitSetupTask = tasks.register<ValidateGitSetupTask>("validateGitSetup") {
  group = "Setup"
  description = "Ensures git modules and LFS objects are fetched correctly"

  mainDir.set(layout.projectDirectory.dir(".."))
  gitmodulesFile.set(layout.projectDirectory.file("../.gitmodules"))
  submoduleMarkers.from(providers.fileContents(
    layout.projectDirectory.file("../.gitmodules")
  ).asText.map { gitmodules ->
    Regex("""^\s*path\s*=\s*(.+)$""", RegexOption.MULTILINE)
      .findAll(gitmodules).map { it.groupValues[1].trim() }.map { "../$it/.git" }.toList()
  })
  lfsFiles.from(
    layout.projectDirectory.dir(
      "../tdlib/src/main/libs"
    ).asFileTree.matching {
      include("*/*/*.so")
      include("*/*/*/*.so")
    },
    layout.projectDirectory.dir(
      "../tdlib/openssl"
    ).asFileTree.matching {
      include("*/*/lib/libcryptox.so")
      include("*/*/lib/libsslx.so")
      include("*/*/*/lib/libcryptox.so")
      include("*/*/*/lib/libsslx.so")
    }
  )
}

val generateThemes = tasks.register<GenerateThemesTask>("generateThemes") {
  group = "Setup"
  description = "Generates fresh ids, theme resources and utility methods based on current theme files"
  // Input
  colorsAndProperties.set(layout.projectDirectory.file(
    "src/main/other/themes/colors-and-properties.xml"
  ))
  themeFiles.from(layout.projectDirectory.dir(
    "src/main/other/themes"
  ).asFileTree.matching {
    include("*.tgx-theme")
  })
  // Output
  resOutputDir.set(layout.buildDirectory.dir(
    "generated/tgx/themes/res"
  ))
  javaOutputDir.set(layout.buildDirectory.dir(
    "generated/tgx/themes/java"
  ))
  kotlinOutputDir.set(layout.buildDirectory.dir(
    "generated/tgx/themes/kotlin"
  ))
}
val generateLangFunctions = tasks.register<GenerateLangFunctions>("generateLangFunctions") {
  group = "Setup"
  description = "Generates extra string resources and utility methods based on strings.xml"
  // Input
  stringsXml.set(layout.projectDirectory.file(
    "src/main/res/values/strings.xml"
  ))
  colorIdJava.set(generateThemes.flatMap {
    it.javaOutputDir.file(
      "org/thunderdog/challegram/theme/ColorId.java"
    )
  })
  propertyIdJava.set(generateThemes.flatMap {
    it.javaOutputDir.file(
      "org/thunderdog/challegram/theme/PropertyId.java"
    )
  })
  // Output
  resOutputDir.set(layout.buildDirectory.dir(
    "generated/tgx/strings/res"
  ))
  kotlinOutputDir.set(layout.buildDirectory.dir(
    "generated/tgx/strings/kotlin"
  ))
}
val generateEmojiSetsTask = tasks.register<GenerateEmojiSetsTask>("checkEmojiKeyboard") {
  group = "Setup"
  description = "Checks that all supported emoji can be entered from the keyboard"
  // Input
  emojiCode.set(layout.projectDirectory.file(
    "src/main/java/org/thunderdog/challegram/tool/EmojiCode.java"
  ))
  emojiCodeColored.set(layout.projectDirectory.file(
    "src/main/java/org/thunderdog/challegram/tool/EmojiCodeColored.java"
  ))
  // Output
  kotlinOutputDir.set(layout.buildDirectory.dir(
    "generated/tgx/emojis/kotlin"
  ))
}
val generateExceptions = tasks.register<GenerateExceptionsTask>("updateExceptions") {
  group = "Setup"
  description = "Updates exception class names with the app or TDLib version number in order to have separate group on Google Play Developer Console"
  applicationVersion.set(
    config.applicationVersion
  )
  javaOutputDir.set(layout.buildDirectory.dir(
    "generated/tgx/exceptions/java"
  ))
}
// TGx101 test builds (-Ptgx101Test=true, user 2026-10-07 «тестовые версии … чтобы ставились отдельно с буквой Т»):
// the old TGx101 package (it is in google-services.json, so push works), «PlumaGram Т», an icon with «Т» —
// installs next to the public com.plumagram.app with its own data
val tgx101Test = providers.gradleProperty("tgx101Test").map { it.toBoolean() }.getOrElse(false)
val tgx101AppId = if (tgx101Test) "com.tgx101.app" else config.applicationId
val tgx101AppName = if (tgx101Test) config.applicationName + " Т" else config.applicationName

val validateApiTokens = tasks.register<ValidateApiTokensTask>("validateApiTokens") {
  group = "Setup"
  description = "Validates some API tokens to make sure they work properly and won't cause problems"
  applicationId.set(
    tgx101AppId
  )
  // A builder's own Firebase config in src/release (kept out of git) wins over the upstream one.
  googleServicesJson.set(layout.projectDirectory.file(
    if (file("src/release/google-services.json").exists()) "src/release/google-services.json" else "google-services.json"
  ))
}
val fetchLocalizedStrings = tasks.register<FetchLocalizedStringsTask>("fetchLocalizedStrings") {
  group = "Setup"
  description = "Generates and updates all strings.xml resources based on translations.telegram.org"
  resOutputDir.set(layout.buildDirectory.dir(
    "generated/tgx/locales/res"
  ))
}

val patchJetpackMediaTasks = Sdk.VARIANTS.values.associateBy({ it.jetpackMediaFlavor }) { variant ->
  tasks.register<PatchJetpackMediaTask>(
    "patchJetpackMedia${variant.flavor.uppercaseFirstChar()}"
  ) {
    group = "Setup"
    description = "Copies patched androidx-media extensions for ${variant.flavor} flavor"
    inputDirs.from(Config.ANDROIDX_MEDIA_EXTENSIONS.map { extension ->
      layout.projectDirectory.dir(
        "thirdparty/androidx-media/${
          variant.jetpackMediaFlavor
        }/libraries/$extension/src/main/jni"
      )
    })
    outputDir.set(layout.buildDirectory.dir(
      "generated/tgx/androidx-media/${variant.jetpackMediaFlavor}"
    ))
    dependsOn(validateGitSetupTask)
  }
}

val patchJetpackMedia = tasks.register("patchJetpackMedia") {
  group = "Setup"
  description = "Copies patched androidx-media extensions for all flavors"
  dependsOn(patchJetpackMediaTasks.values)
}

val patchOpusTask = tasks.register<PatchOpusTask>(
  "patchOpus"
) {
  group = "Setup"
  description = "Creates a patched copy of opus"
  msys2Dir.set(msys2Directory(config.msys2Dir))
  inputDir.set(layout.projectDirectory.dir(
    "jni/third_party/opus"
  ))
  inputSources.from(inputDir.asFileTree.matching {
    exclude(
      ".git",
      ".github",
      "doc",
      "tests",
      "**/*.md"
    )
  })
  outputDir.set(layout.buildDirectory.dir(
    "generated/tgx/opus"
  ))
  modelCacheDir.set(gradle.gradleUserHomeDir.resolve("caches/tgx/opus"))
  dependsOn(validateGitSetupTask)
}

val generateOpusDnnWeightsTask = tasks.register<GenerateOpusDnnWeightsTask>(
  "generateOpusDnnWeights"
) {
  group = "Setup"
  description = "Generates the weights of DRED and deep PLC of opus for calls"
  msys2Dir.set(msys2Directory(config.msys2Dir))
  opusDir.set(patchOpusTask.flatMap { it.outputDir })
  outputDir.set(layout.buildDirectory.dir(
    "generated/tgx/opus-dnn-weights"
  ))
}

val deflatePrismaGrammarsTask = tasks.register<DeflateFileTask>(
  "deflatePrismaGrammars"
) {
  group = "Setup"
  description = "Compresses the grammars of libprisma, which libtgxjni.so includes"
  inputFile.set(layout.projectDirectory.file(
    "jni/third_party/libprisma/libprisma/grammars.dat"
  ))
  outputFile.set(layout.buildDirectory.file(
    "generated/tgx/prisma/grammars.dat.z"
  ))
  dependsOn(validateGitSetupTask)
}

val buildLibvpxTasks = Sdk.VARIANTS.values.filter {
  (it.usesLegacyNdk == useLegacyNdk || config.build.primaryNdkVersion == config.build.legacyNdkVersion)
}.flatMap { sdkVariant ->
  val abiVariants = if (sdkVariant.minSdk >= 21) {
    arrayOf("arm64", "arm32", "x86", "x64")
  } else {
    arrayOf("arm32", "x86")
  }
  abiVariants.map { abiVariant ->
    Pair(Pair(sdkVariant.flavor, abiVariant), tasks.register<BuildLibvpxTask>(
      "buildLibvpx${sdkVariant.flavor.uppercaseFirstChar()}${abiVariant.uppercaseFirstChar()}"
    ) {
      group = "Setup"
      description = "Builds libvpx for ${sdkVariant.flavor}, $abiVariant flavor"
      // System
      sdkDir.set(File(config.sdkDir))
      msys2Dir.set(msys2Directory(config.msys2Dir))
      ndkVersion.set(android.ndkVersion)
      hostTag.set(findHostTag())
      // Input
      inputDir.set(layout.projectDirectory.dir(
        "jni/third_party/libvpx"
      ))
      inputSources.from(inputDir.asFileTree.matching {
        exclude(
          ".git",
          "test",
          "third_party",
          "tools",
          "examples",
          "*.md"
        )
      })
      sdkFlavor.set(sdkVariant.flavor)
      abi.set(abiVariant.toAbiFilter())
      // Output
      buildDir.set(layout.buildDirectory.dir(
        "generated/tgx/libvpx-build/${sdkVariant.flavor}/${abiVariant.toAbiFilter()}"
      ))
      outputDir.set(layout.buildDirectory.dir(
        "generated/tgx/libvpx/${sdkVariant.flavor}/${abiVariant.toAbiFilter()}"
      ))
      dependsOn(validateGitSetupTask)
    })
  }
}.toMap()
val buildLibvpxTask = tasks.register("buildLibvpx") {
  group = "Setup"
  description = "Builds libvpx for all flavors"
  dependsOn(buildLibvpxTasks.values)
}

val buildFfmpegTasks = Sdk.VARIANTS.values.filter {
  (it.usesLegacyNdk == useLegacyNdk || config.build.primaryNdkVersion == config.build.legacyNdkVersion)
}.flatMap { sdkVariant ->
  val abiVariants = if (sdkVariant.minSdk >= 21) {
    arrayOf("arm64", "arm32", "x86", "x64")
  } else {
    arrayOf("arm32", "x86")
  }
  abiVariants.map { abiVariant ->
    val key = Pair(sdkVariant.flavor, abiVariant)
    val task = tasks.register<BuildFfmpegTask>(
      "buildFfmpeg${sdkVariant.flavor.uppercaseFirstChar()}${abiVariant.uppercaseFirstChar()}"
    ) {
      group = "Setup"
      description = "Builds FFmpeg for ${sdkVariant.flavor}, $abiVariant flavor"
      // System
      sdkDir.set(File(config.sdkDir))
      msys2Dir.set(msys2Directory(config.msys2Dir))
      ndkVersion.set(android.ndkVersion)
      hostTag.set(findHostTag())
      // Input
      inputDir.set(layout.projectDirectory.dir(
        "jni/third_party/ffmpeg"
      ))
      inputSources.from(inputDir.asFileTree.matching {
        exclude(
          ".git",
          "doc",
          "tests",
          "*.md"
        )
      })
      sdkFlavor.set(sdkVariant.flavor)
      abi.set(abiVariant.toAbiFilter())
      libvpxDir.set(layout.buildDirectory.dir(
        "generated/tgx/libvpx/${sdkVariant.flavor}/${abiVariant.toAbiFilter()}"
      ))
      // Output
      buildDir.set(layout.buildDirectory.dir(
        "generated/tgx/ffmpeg-build/${sdkVariant.flavor}/${abiVariant.toAbiFilter()}"
      ))
      outputDir.set(layout.buildDirectory.dir(
        "generated/tgx/ffmpeg/${sdkVariant.flavor}/${abiVariant.toAbiFilter()}"
      ))
      dependsOn(validateGitSetupTask, buildLibvpxTasks[key] ?: error("libvpx task not found for $key"))
    }
    Pair(key, task)
  }
}.toMap()
val buildFfmpegTask = tasks.register("buildFfmpeg") {
  group = "Setup"
  description = "Builds FFmpeg for all flavors"
  dependsOn(buildFfmpegTasks.values)
}

val buildNativeTasks = mutableMapOf<String, TaskProvider<*>>()


//noinspection WrongGradleMethod
android {
  // TGx101: native libraries compressed in the APK (arm64 53 MB instead of 101 MB with the speech engine);
  // Android unpacks them on install
  packaging { jniLibs { useLegacyPackaging = true } }
  namespace = "org.thunderdog.challegram"

  lint {
    disable += arrayOf(
      "MissingTranslation",
      "RtlHardcoded",
      "ClickableViewAccessibility",
      "ViewConstructor",
      "VectorPath",
      "LocaleFolder",
      "StringFormatCount",
      "IconDuplicates",

      "MissingPermission",
      "ScopedStorage",
      "SelectedPhotoAccess",

      "AppCompatCustomView",
      "AppCompatResource",
      "UseCompatLoadingForDrawables",

      // FIXME
      "UnusedResources",
      "ThreadConstraint",
      "SwitchIntDef",
      "WrongConstant"
    )
    checkDependencies = true
  }

  externalNativeBuild {
    cmake {
      path("jni/CMakeLists.txt")
    }
  }

  defaultConfig {
    applicationId = tgx101AppId
    targetSdk = config.build.targetSdkVersion
    multiDexEnabled = true

    // TGx101: the displayed name comes from app.name (PlumaGram)
    resValue("string", "AppName", tgx101AppName)
    resValue("string", "account_type", "${tgx101AppId}.sync.account")
    resValue("string", "content_authority", "${tgx101AppId}.sync.provider")
    resValue("string", "contacts_account_type", "${tgx101AppId}.contacts")

    buildConfigString("PROJECT_NAME", config.applicationName)
    buildConfigField("boolean", "FIREBASE_MESSAGING_ENABLED", "true") // TGX 1826: our builds always carry Firebase messaging
    buildConfigField("boolean", "TEST_HOOKS_ENABLED", "false") // TGX 1826: their test build types only
    buildConfigString("SAFETYNET_API_KEY", config.safetyNetToken)

    buildConfigString("DOWNLOAD_URL", config.appDownloadUrl)
    buildConfigString("GOOGLE_PLAY_URL", config.googlePlayUrl)
    buildConfigString("GALAXY_STORE_URL", config.galaxyStoreUrl)
    buildConfigString("HUAWEI_APPGALLERY_URL", config.huaweiAppGalleryUrl)
    buildConfigString("AMAZON_APPSTORE_URL", config.amazonAppStoreUrl)

    buildConfigString("TGX_EXTENSION", config.extension)

    buildConfigString("JNI_VERSION", config.nativeLibraryVersion)
    buildConfigString("LEVELDB_VERSION", config.leveldbVersion)

    buildConfigString("TDLIB_REMOTE_URL", "https://github.com/tdlib/td")

    buildConfigField("boolean", "EXPERIMENTAL", config.isExperimentalBuild.toString())
    buildConfigField("boolean", "TGX101_TRIAL", (project.findProperty("tgx101Diag") == "true" || project.hasProperty("tgx101NextBuild")).toString()) // TGx101: a trial on our own phones, never a release
    buildConfigField("boolean", "TGX101_DIAG", (project.findProperty("tgx101Diag") == "true").toString()) // TGx101: startup diagnostics build
    // TGx101 (user 2026-10-08 09:1x «вернул бы как было… эти правки — на тестовую, релиз без них, нужны тесты»): the chat
    // motion engine and the menu ↔ field transition live only in the test builds («PlumaGram Т»)
    buildConfigField("boolean", "TGX101_TEST", tgx101Test.toString())

    buildConfigInt("TARGET_SDK_INT", config.build.targetSdkVersion)

    buildConfigInt("TELEGRAM_API_ID", config.telegramApiId)
    buildConfigString("TELEGRAM_API_HASH", config.telegramApiHash)

    buildConfigString("TELEGRAM_RESOURCES_CHANNEL", Telegram.RESOURCES_CHANNEL)
    buildConfigString("TELEGRAM_UPDATES_CHANNEL", Telegram.UPDATES_CHANNEL)

    buildConfigInt("EMOJI_VERSION", config.emojiVersion)
    buildConfigString("EMOJI_BUILTIN_ID", Emoji.BUILTIN_ID)

    buildConfigString("LANGUAGE_PACK", Telegram.LANGUAGE_PACK)

    buildConfigString("THEME_FILE_EXTENSION", App.THEME_EXTENSION)

    buildConfigString("OPUS_DNN_WEIGHTS_ASSET", Config.OPUS_DNN_WEIGHTS_ASSET)

    // Library versions in BuildConfig.java

    var tdlibVersion = ""
    val tdlibCommit = requireFile(project.isolated.rootProject.projectDirectory.file("tdlib/version.txt").asFile).bufferedReader().readLine().take(7)
    val tdlibVersionFile = requireFile(project.isolated.rootProject.projectDirectory.file("tdlib/source/td/CMakeLists.txt").asFile)
    tdlibVersionFile.bufferedReader().use { reader ->
      val regex = Regex("^project\\(TDLib VERSION (\\d+\\.\\d+\\.\\d+) LANGUAGES CXX C\\)$")
      while (true) {
        val line = reader.readLine() ?: break
        val result = regex.find(line)
        if (result != null) {
          tdlibVersion = "${result.groupValues[1]}-${tdlibCommit}"
          break
        }
      }
    }
    if (tdlibVersion.isEmpty()) {
      fatal("TDLib not found!")
    }

    buildConfigString("TDLIB_VERSION", tdlibVersion)

    val tgxGitVersionProvider = providers.of(GitInformationSource::class) {
      parameters.module = layout.projectDirectory
    }
    val tgxGit = tgxGitVersionProvider.get()

    // TGx101: "origin" is the upstream Telegram X repository, but the commits live in the fork's repository
    val tgx101RepoUrl = "https://github.com/Ivan-k0/plumagram-android"
    val sourcesUrl = config.sourceCodeUrl.takeIf {
      it.isNotEmpty()
    } ?: tgx101RepoUrl
    buildConfigString("REMOTE_URL", tgx101RepoUrl)
    buildConfigString("COMMIT_URL", "$tgx101RepoUrl/tree/${tgxGit.commitHashLong}")
    buildConfigString("TGX101_BASE_URL", "https://github.com/TGX-Android/Telegram-X/tree/9291ce110ccc852c0b7043b92f4ac19c4e651242")
    buildConfigString("COMMIT", tgxGit.commitHashShort)
    buildConfigString("COMMIT_FULL", tgxGit.commitHashLong)
    buildConfigLong("COMMIT_DATE", tgxGit.commitDate)
    buildConfigString("SOURCES_URL", sourcesUrl)

    buildConfigField("long[]", "PULL_REQUEST_ID", "{${
      config.pullRequests.joinToString(", ") { it.id.toString() }
    }}")
    buildConfigField("long[]", "PULL_REQUEST_COMMIT_DATE", "{${
      config.pullRequests.joinToString(", ") { it.commitDate.toString() }
    }}")
    buildConfigField("String[]", "PULL_REQUEST_COMMIT", "{${
      config.pullRequests.joinToString(", ") { "\"${it.commitShort}\"" }
    }}")
    buildConfigField("String[]", "PULL_REQUEST_COMMIT_FULL", "{${
      config.pullRequests.joinToString(", ") { "\"${it.commitLong}\"" }
    }}")
    buildConfigField("String[]", "PULL_REQUEST_URL", "{${
      config.pullRequests.joinToString(", ") { "\"${tgxGit.remoteUrl}/pull/${it.id}/files/${it.commitLong}\"" }
    }}")
    buildConfigField("String[]", "PULL_REQUEST_AUTHOR", "{${
      config.pullRequests.joinToString(", ") { "\"${it.author}\"" }
    }}")

    // OpenSSL version

    val openSslGit = providers.of(GitInformationSource::class) {
      parameters.module = layout.projectDirectory.dir("../tdlib/source/openssl")
    }.get()
    buildConfigString("OPENSSL_COMMIT", openSslGit.commitHashShort)
    buildConfigString("OPENSSL_COMMIT_URL", openSslGit.commitUrl)

    // WebRTC version

    val webrtcGit = providers.of(GitInformationSource::class) {
      parameters.module = layout.projectDirectory.dir("jni/tgvoip/third_party/webrtc")
    }.get()
    buildConfigString("WEBRTC_COMMIT", webrtcGit.commitHashShort)
    buildConfigString("WEBRTC_COMMIT_URL", webrtcGit.commitUrl)

    // tgcalls version

    val tgcallsGit = providers.of(GitInformationSource::class) {
      parameters.module = layout.projectDirectory.dir("jni/tgvoip/third_party/tgcalls")
    }.get()
    buildConfigString("TGCALLS_COMMIT", tgcallsGit.commitHashShort)
    buildConfigString("TGCALLS_COMMIT_URL", tgcallsGit.commitUrl)

    // FFmpeg version

    val ffmpegGit = providers.of(GitInformationSource::class) {
      parameters.module = layout.projectDirectory.dir("jni/third_party/ffmpeg")
    }.get()
    buildConfigString("FFMPEG_COMMIT", ffmpegGit.commitHashShort)
    buildConfigString("FFMPEG_COMMIT_URL", ffmpegGit.commitUrl)

    // WebP version

    val webpGit = providers.of(GitInformationSource::class) {
      parameters.module = layout.projectDirectory.dir("jni/third_party/webp")
    }.get()
    buildConfigString("WEBP_COMMIT", webpGit.commitHashShort)
    buildConfigString("WEBP_COMMIT_URL", webpGit.commitUrl)

    // Set application version

    val timeZone = TimeZone.getTimeZone("UTC")
    val then = Calendar.getInstance(timeZone)
    then.timeInMillis = config.creationDateMillis
    val now = Calendar.getInstance(timeZone)
    now.timeInMillis = tgxGit.commitDate * 1000L
    if (now.timeInMillis < then.timeInMillis)
      fatal("Invalid commit time!")
    val minorVersion = monthYears(now, then)

    versionCode = config.applicationVersion
    versionName = "${config.majorVersion}.${minorVersion}"
  }

  sourceSets.getByName("main") {
    // TODO: Exclude in FOSS variant
    kotlin.directories += "src/google/main/java"
    java.directories += "src/google/main/java"
  }
  if (tgx101Test) {
    sourceSets.getByName("release") {
      res.directories += "src/tgx101Test/res" // the launcher icon with «Т» over the main one
    }
  }

  lint {
    disable += "MissingTranslation"
    checkDependencies = true
  }

  buildFeatures {
    buildConfig = true
    resValues = true
  }

  flavorDimensions += arrayOf("SDK", "ABI")
  androidComponents.disableRudimentaryVariants { sdkVariant, abiVariant ->
    maxOf(sdkVariant.minSdk, abiVariant.minSdk) >= ndkMinSdkVersion &&
    (sdkVariant.usesLegacyNdk == useLegacyNdk || config.build.primaryNdkVersion == config.build.legacyNdkVersion)
  }
  productFlavors {
    Sdk.VARIANTS.forEach { (sdkIndex, variant) ->
      create(variant.flavor) {
        dimension = "SDK"
        isDefault = sdkIndex == Sdk.LATEST

        if (generateBaselineProfile && !variant.isLatest) {
          matchingFallbacks += Sdk.VARIANTS[Sdk.LATEST]!!.flavor
        }
        Sdk.VARIANTS.forEach { (subSdkIndex, subVariant) ->
          buildConfigBool("${subVariant.flavor.uppercase()}_FLAVOR", sdkIndex == subSdkIndex)
        }

        buildConfigBool("CALLS_AVAILABLE", !variant.isLegacy)

        val selectedMinSdk = maxOf(
          variant.minSdk,
          Config.MIN_SDK_VERSION_HUAWEI.takeIf { config.isHuaweiBuild } ?: 0,
          ndkMinSdkVersion
        )
        minSdk = selectedMinSdk
        if (selectedMinSdk < 21) {
          proguardFile("proguard-r8-bug-android-4.x-workaround.pro")
        }
        if (project.findProperty("tgx101Diag") != "true") {
          proguardFile("proguard-no-diag.pro") // TGx101: the journal's calls and their text out of builds without it
        }

        if (selectedMinSdk > Sdk.VARIANTS[Sdk.LEGACY]!!.minSdk) {
          lint {
            disable += "ObsoleteSdkInt"
          }
        }

        val flags = listOf(
          "-w",
          "-Werror=return-type",
          "-ferror-limit=0",
          "-fno-exceptions",

          "-O3",
          "-finline-functions"
        )
        externalNativeBuild.cmake {
          targets += "tgxjni"
          if (!variant.isLegacy) {
            targets += "tgcallsjni"
          }
          arguments(
            "-DANDROID_PLATFORM=android-${selectedMinSdk}",
            "-DANDROID_MIN_SDK_VERSION=${selectedMinSdk}",
            // TGx101: always shared — TDLib (since tdlib/td@4c6377a) is built with c++_shared for every NDK, the Android 4 build had
            // no libc++_shared.so and crashed at start (BlackBerry Z30, Android 4.3, 0.2.934, 2026-11-12)
            "-DANDROID_STL=c++_shared",
            "-DCMAKE_BUILD_WITH_INSTALL_RPATH=ON",
            "-DCMAKE_SKIP_RPATH=ON",
            "-DCMAKE_C_VISIBILITY_PRESET=hidden",
            "-DCMAKE_CXX_VISIBILITY_PRESET=hidden",
            "-DCMAKE_SHARED_LINKER_FLAGS=-Wl,--gc-sections,--icf=safe -Wl,--build-id=sha1",
            "-DCMAKE_C_FLAGS=-D_LARGEFILE_SOURCE=1 ${flags.joinToString(" ")}",
            "-DCMAKE_CXX_FLAGS=-std=c++17 ${flags.joinToString(" ")}",
            "-DTGX_FLAVOR=${variant.flavor}",
            "-DTGX_BRANCH_PROTECTION=${if (variant.usesBranchProtection) "ON" else "OFF"}",
            "-DTGX_ROOT_DIR=${project.isolated.rootProject.projectDirectory.asFile.absoluteFile.invariantSeparatorsPath}",
            "-DFFMPEG_LIBS=${Config.FFMPEG_LIBS.joinToString(";")}"
          )

          val dirs = mapOf(
            "ANDROIDX_MEDIA_DIR" to layout.buildDirectory.dir(
              "generated/tgx/androidx-media/${variant.jetpackMediaFlavor}"
            ),
            "OPUS_DIR" to layout.buildDirectory.dir(
              "generated/tgx/opus"
            ),
            "LIBVPX_DIR" to layout.buildDirectory.dir(
              "generated/tgx/libvpx/${variant.flavor}"
            ),
            "FFMPEG_DIR" to layout.buildDirectory.dir(
              "generated/tgx/ffmpeg/${variant.flavor}"
            ),
            "PRISMA_GRAMMARS_DIR" to layout.buildDirectory.dir(
              "generated/tgx/prisma"
            )
          ).map {
            "-D${it.key}=${it.value.get().asFile.absoluteFile.invariantSeparatorsPath}"
          }.toTypedArray()
          arguments(*dirs)
        }

        sourceSets.getByName(variant.flavor) {
          Config.ANDROIDX_MEDIA_EXTENSIONS.forEach { extension ->
            java.directories += "thirdparty/androidx-media/${
              variant.jetpackMediaFlavor
            }/libraries/${extension}/src/main/java"
          }
          val extraFolders = findExtraFolders(variant)
          extraFolders.forEach { folderName ->
            kotlin.directories += "src/$folderName/kotlin"
            java.directories += "src/$folderName/java"
            res.directories += "src/$folderName/res"

            // TODO: Exclude in FOSS variant
            kotlin.directories += "src/google/$folderName/kotlin"
            java.directories += "src/google/$folderName/java"
          }
        }

        var extraProguardFileCount = 0

        arrayOf(
          "exoplayer",
          "common",
          "transformer",
          "extractor",
          "muxer",
          "decoder",
          "container",
          "datasource",
          "database",
          "effect"
        ).plus(Config.ANDROIDX_MEDIA_EXTENSIONS).forEach { extension ->
          val proguardFile = project.layout.projectDirectory.file(
            "thirdparty/androidx-media/${
              variant.jetpackMediaFlavor
            }/libraries/${extension}/proguard-rules.txt"
          ).asFile
          if (proguardFile.exists()) {
            extraProguardFileCount++
            proguardFile(proguardFile)
          }
        }

        if (extraProguardFileCount > 0) {
          project.logger.lifecycle("[proguard]: Applied $extraProguardFileCount extra proguard files for \"${variant.flavor}\" flavor")
        } else {
          fatal("Unable to find any proguard files for ${variant.flavor} flavor")
        }
      }
    }

    Abi.VARIANTS.filter { (abiIndex, variant) ->
      (generateBaselineProfile || !variant.isTestingLab)
    }.forEach { (abiIndex, variant) ->
      create(variant.flavor) {
        dimension = "ABI"
        isDefault = abiIndex == 0

        if (generateBaselineProfile && !variant.isTestingLab) {
          matchingFallbacks += Abi.VARIANTS[Abi.LAB]!!.flavor
        }
        Abi.VARIANTS.forEach { (subAbiIndex, subVariant) ->
          buildConfigBool("${subVariant.flavor.uppercase()}_FLAVOR", abiIndex == subAbiIndex)
        }

        ndkVersion = appliedNdkVersion
        buildConfigString("NDK_VERSION", ndkVersion)
        buildConfigBool("SHARED_STL", true) // TGx101: see ANDROID_STL above
        buildConfigBool("WEBP_ENABLED", true)
        if (ndk.abiFilters.isNotEmpty())
          error(ndk.abiFilters.joinToString())
        ndk.abiFilters.addAll(variant.filters)
        externalNativeBuild.ndkBuild.abiFilters(*variant.filters)
        externalNativeBuild.cmake.abiFilters(*variant.filters)
      }
    }
  }

  androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
      if (!config.isExperimentalBuild) {
        variant.lifecycleTasks.registerPreBuild(validateApiTokens)
      }
      variant.sources.res?.addGeneratedSourceDirectory(
        fetchLocalizedStrings, FetchLocalizedStringsTask::resOutputDir
      )
    }

    onVariants { variant ->
      val abiFlavor = variant.productFlavors.first { it.first == "ABI" }.second
      val sdkFlavor = variant.productFlavors.first { it.first == "SDK" }.second

      val (abi, abiVariant) = Abi.VARIANTS.entries.first { it.value.flavor == abiFlavor }
      val (sdk, sdkVariant) = Sdk.VARIANTS.entries.first { it.value.flavor == sdkFlavor }

      val nativeBuildTasks = mutableListOf<TaskProvider<out Task>>()

      nativeBuildTasks.addAll(arrayOf(
        patchJetpackMediaTasks[sdkVariant.jetpackMediaFlavor]!!,
        patchOpusTask,
        deflatePrismaGrammarsTask
      ))

      abiVariant.filters.filter {
        sdkVariant.minSdk >= 21 || it == "armeabi-v7a" || it == "x86"
      }.map {
        Pair(sdkVariant.flavor, it.toAbiVariant())
      }.forEach { key ->
        val buildLibvpxTask = buildLibvpxTasks[key] ?: error("libvpx task not found for $key")
        val buildFfmpegTask = buildFfmpegTasks[key] ?: error("ffmpeg task not found for $key")
        nativeBuildTasks += buildLibvpxTask
        nativeBuildTasks += buildFfmpegTask
      }

      val buildNativeTask = tasks.register<ValidateNativeBuildTask>("buildNativeDependencies${variant.name.uppercaseFirstChar()}") {
        group = "Setup"
        description = "Builds native dependencies for ${sdkVariant.flavor}, $abiVariant flavor and validates output"
        jetpackMediaDir.set(layout.buildDirectory.dir(
          "generated/tgx/androidx-media/${sdkVariant.jetpackMediaFlavor}"
        ))
        opusDir.set(layout.buildDirectory.dir(
          "generated/tgx/opus"
        ))
        libvpxDirs.from(abiVariant.filters.map { abiFilter ->
          layout.buildDirectory.dir(
            "generated/tgx/libvpx/${sdkVariant.flavor}/$abiFilter"
          )
        })
        ffmpegDirs.from(abiVariant.filters.map { abiFilter ->
          layout.buildDirectory.dir(
            "generated/tgx/ffmpeg/${sdkVariant.flavor}/$abiFilter"
          )
        })
        dependsOn(*nativeBuildTasks.toTypedArray())
      }
      variant.lifecycleTasks.registerPreBuild(validateGitSetupTask, buildNativeTask)
      buildNativeTasks["${sdkVariant.flavor}${abiVariant.flavor.uppercaseFirstChar()}"] = buildNativeTask

      variant.sources.res?.apply {
        addGeneratedSourceDirectory(
          generateThemes, GenerateThemesTask::resOutputDir
        )
        addGeneratedSourceDirectory(
          generateLangFunctions, GenerateLangFunctions::resOutputDir
        )
      }
      variant.sources.java?.apply {
        addGeneratedSourceDirectory(
          generateThemes, GenerateThemesTask::javaOutputDir
        )
        addGeneratedSourceDirectory(
          generateExceptions, GenerateExceptionsTask::javaOutputDir
        )
      }
      variant.sources.kotlin?.apply {
        addGeneratedSourceDirectory(
          generateThemes, GenerateThemesTask::kotlinOutputDir
        )
        addGeneratedSourceDirectory(
          generateLangFunctions, GenerateLangFunctions::kotlinOutputDir
        )
        addGeneratedSourceDirectory(
          generateEmojiSetsTask, GenerateEmojiSetsTask::kotlinOutputDir
        )
      }
      if (!sdkVariant.isLegacy) {
        variant.sources.assets?.addGeneratedSourceDirectory(
          generateOpusDnnWeightsTask, GenerateOpusDnnWeightsTask::outputDir
        )
      }
    }

    onVariants { variant ->
      val abiFlavor = variant.productFlavors.first { it.first == "ABI" }.second
      val sdkFlavor = variant.productFlavors.first { it.first == "SDK" }.second

      val (abi, abiVariant) = Abi.VARIANTS.entries.first { it.value.flavor == abiFlavor }
      val (sdk, sdkVariant) = Sdk.VARIANTS.entries.first { it.value.flavor == sdkFlavor }

      val flavorVersionCode = if (variant.debuggable) 0 else {
        sdk * 100 + abi
      }
      val flavorVersionNameSuffix = StringBuilder().apply {
        if (config.extension != "none") {
          append("-${config.extension}")
        }
        if (!sdkVariant.displayName.isNullOrEmpty()) {
          append("-${sdkVariant.displayName}")
        }
        if (abiVariant.displayName != "universal" || (config.extension == "none" && sdkVariant.displayName.isNullOrEmpty())) {
          append("-${abiVariant.displayName}")
        }
        if (variant.debuggable) {
          append("-debug")
        }
      }.toString()

      // Mod build number: count of TGx101 commits (by the mod author), so every mod build
      // gets a higher versionCode and installs over the previous one. Doesn't depend on
      // the upstream base, so nothing here changes when moving to a new Telegram X version.
      val modBuild = providers.exec {
        commandLine("git", "rev-list", "--count", "--author=188923247+Ivan-k0@users.noreply.github.com", "HEAD")
        workingDir(rootDir)
      }.standardOutput.asText.get().trim().toIntOrNull() ?: 0
      // (2026-10-20: the 1000th mod commit) past 999 the count simply carries into the base's digits — versionCode still
      // only grows (installs over the previous build) and stays far from the Int limit
      require(modBuild in 0..99999) { "modBuild out of range: $modBuild" }
      // 0.2 began at mod build 848 (2026-10-16), 0.3 at 1854 (2026-11-13, user «следующие версии уже идут под 0.3»): the
      // shown number was 0.3.<builds since then>; versionCode keeps the full count, so it still only grows.
      // 0.4 begins at mod build 2590 (2026-12-28, user «0.4.1 версия пусть будет»): that very build is 0.4.1.
      val modVersion = "0.4"
      val commitPatch = modBuild - 2589
      require(commitPatch >= 0) { "modBuild below the 0.4 start: $modBuild" }
      // (user 2026-12-19 «перед коммитом добавлять к цифре кол-во пройденных версий»): every build installed between
      // commits gets the next number too; -Ptgx101NextBuild takes the next one, the number never goes back after a commit
      // (computed once per build, not once per variant)
      val modPatch = (project.extra.properties["tgx101ShownPatch"] as Int?) ?: run {
        val shownFile = rootDir.resolve(".gradle/tgx101-shown-patch-$modVersion") // its own count for every 0.x
        val lastShown = if (shownFile.exists()) shownFile.readText().trim().toIntOrNull() ?: 0 else 0
        val shown = if (project.hasProperty("tgx101NextBuild")) {
          maxOf(commitPatch, lastShown + 1).also { shownFile.parentFile.mkdirs(); shownFile.writeText(it.toString()) }
        } else {
          maxOf(commitPatch, lastShown)
        }
        project.extra["tgx101ShownPatch"] = shown
        shown
      }

      var baseVersionCode: Int? = null
      var baseVersionName: String? = null
      var fileName: String? = null

      variant.outputs.forEach { output ->
        baseVersionCode = output.versionCode.get()
        val modifiedVersionCode = (baseVersionCode * 1000 + modBuild) * 1000 + flavorVersionCode
        output.versionCode.set(modifiedVersionCode)

        baseVersionName = output.versionName.get()
        // TGx101's own version, shown in the app; the upstream base version stays in ORIGINAL_VERSION_NAME.
        val modifiedVersionName = "$modVersion.$modPatch${flavorVersionNameSuffix.replace(Regex("-universal(?=-|$)"), "")}"
        output.versionName.set(modifiedVersionName)

        fileName = "TGx101-$modVersion${flavorVersionNameSuffix.replace(Regex("-universal(?=-|$)"), "")}"
        if (output is VariantOutputImpl) {
          output.outputFileName.set("$fileName.apk")
        }
      }
      require(baseVersionCode != null && baseVersionName != null && fileName != null)

      val recaptchaVersion = selectApiFlavor(
        sdkVariant,
        libs.google.recaptcha.legacy,
        libs.google.recaptcha.lollipop,
        libs.google.recaptcha.marshmallow,
        libs.google.recaptcha.latest
      ).get().version!!
      require(recaptchaVersion.isNotEmpty() && recaptchaVersion.matches(Regex("^[0-9.]+$"))) {
        "Invalid ReCaptcha version: $recaptchaVersion"
      }

      variant.buildConfigFields!!.apply {
        put("ABI", BuildConfigField(
          "int", abi, null
        ))
        put("RECAPTCHA_VERSION", BuildConfigField(
          "String", "\"$recaptchaVersion\"", null
        ))
        put("ORIGINAL_VERSION_CODE", BuildConfigField(
          "int", baseVersionCode, null
        ))
        put("ORIGINAL_VERSION_NAME", BuildConfigField(
          "String", "\"$baseVersionName.$baseVersionCode\"", null
        ))

        var openSslVersionFull = ""
        var openSslReleaseDate = ""
        // TGX 1826: OpenSSL is split by platform — any platform's header gives the version; the old layout as fallback
        val openSslAbi = abiVariant.filters.first()
        val openSslNdkDir = project.isolated.rootProject.projectDirectory.dir("tdlib/openssl/${ndkVersion}").asFile
        val openSslVersionFile = requireFile(
          openSslNdkDir.listFiles()?.sortedBy { it.name }
            ?.map { it.resolve("$openSslAbi/include/openssl/opensslv.h") }
            ?.firstOrNull { it.exists() }
            ?: openSslNdkDir.resolve("$openSslAbi/include/openssl/opensslv.h")
        )
        openSslVersionFile.bufferedReader().use { reader ->
          val regex = Regex("^# define (OPENSSL_FULL_VERSION_STR|OPENSSL_RELEASE_DATE)\\s*\"([^\"]+)\"$")
          while (true) {
            val line = reader.readLine() ?: break
            val result = regex.find(line)
            if (result != null) {
              val varName = result.groupValues[1]
              val value = result.groupValues[2]
              when (varName) {
                "OPENSSL_FULL_VERSION_STR" -> openSslVersionFull = value
                "OPENSSL_RELEASE_DATE" -> openSslReleaseDate = value
                else -> error(varName)
              }
              if (openSslVersionFull.isNotEmpty() && openSslReleaseDate.isNotEmpty()) {
                break
              }
            }
          }
        }
        if (openSslVersionFull.isEmpty()) {
          fatal("OpenSSL not found!")
        }
        put("OPENSSL_VERSION_FULL", BuildConfigField(
          "String", "\"$openSslVersionFull\"", null
        ))
        put("OPENSSL_RELEASE_DATE", BuildConfigField(
          "String", "\"$openSslReleaseDate\"", null
        ))
      }

      val extraFolders = findExtraFolders(sdkVariant)
      extraFolders.forEach { folderName ->
        variant.sources.manifests.addStaticManifestFile(
          "src/$folderName/AndroidManifest.xml"
        )
        // TODO: Exclude in FOSS variant
        variant.sources.manifests.addStaticManifestFile(
          "src/google/$folderName/AndroidManifest.xml"
        )
      }

      if (variant.isMinifyEnabled) {
        val variantName = variant.name.uppercaseFirstChar()
        val copyTask = project.tasks.register<Copy>(
          "copy${variantName}MappingFile"
        ) {
          description = "Creates a copy of mapping.txt with a build name"
          from(variant.artifacts.get(SingleArtifact.OBFUSCATION_MAPPING_FILE))
          into(project.layout.buildDirectory.dir("outputs/mapping/${variant.name}"))
          rename("mapping.txt", "$fileName.txt")
        }
        project.afterEvaluate {
          project.tasks.findByName("assemble$variantName")?.finalizedBy(copyTask)
        }
      }
    }
  }
}

if (generateBaselineProfile) {
  apply(plugin = libs.plugins.androidx.baselineprofile.get().pluginId)

  extensions.configure<BaselineProfileConsumerExtension> {
    mergeIntoMain = true
    automaticGenerationDuringBuild = false
    saveInSrc = true
    warnings.disabledVariants = false
  }

  afterEvaluate {
    dependencies.add("latestLabReleaseBaselineProfile", project(":baseline-profile"))
  }
}

afterEvaluate {
  tasks.withType<ExternalNativeBuildTask>().configureEach {
    val variantName = variantName.replace(Regex("(Benchmark)?(NonMinified)?(Release|Debug)$", RegexOption.IGNORE_CASE), "")
    val buildNativeTask = buildNativeTasks[variantName]
    require(buildNativeTask != null) {
      "Could not find buildNativeTask for $variantName (${this.variantName})"
    }
    dependsOn(validateGitSetupTask, buildNativeTask)
  }
  tasks.named("preBuild") {
    dependsOn(validateGitSetupTask)
  }
}

dependencies {
  sinceNougatImplementation(libs.androidx.profileinstaller)
  flavorImplementation(
    libs.androidx.tracing.legacy,
    libs.androidx.tracing.lollipop,
    libs.androidx.tracing.latest
  )
  legacyImplementation(libs.androidx.multidex)
  implementation(project(":extension:${config.extension}"))
  // TDLib: https://github.com/tdlib/td/blob/master/CHANGELOG.md
  implementation(project(":tdlib"))
  sinceLollipopImplementation(project(":tgcalls"))
  implementation(project(":vkryl:core"))
  implementation(project(":vkryl:leveldb"))
  implementation(project(":vkryl:android"))
  implementation(project(":vkryl:td"))
  // AndroidX: https://developer.android.com/jetpack/androidx/versions
  flavorImplementation(
    libs.androidx.activity.legacy,
    libs.androidx.activity.lollipop,
    libs.androidx.activity.latest
  )
  flavorImplementation(
    libs.androidx.gridlayout.legacy,
    libs.androidx.gridlayout.latest
  )
  flavorImplementation(
    libs.androidx.recyclerview.legacy,
    libs.androidx.recyclerview.latest
  )
  flavorImplementation(
    libs.androidx.constraintlayout.legacy,
    libs.androidx.constraintlayout.latest
  )
  flavorImplementation(
    libs.androidx.viewpager.legacy,
    libs.androidx.viewpager.latest
  )
  flavorImplementation(
    libs.androidx.browser.legacy,
    libs.androidx.browser.lollipop,
    libs.androidx.browser.latest
  )
  flavorImplementation(
    null,
    libs.androidx.webkit.lollipop,
    libs.androidx.webkit.marshmallow,
    libs.androidx.webkit.latest
  )
  flavorImplementation(
    libs.androidx.work.runtime.legacy,
    libs.androidx.work.runtime.lollipop,
    libs.androidx.work.runtime.marshmallow,
    libs.androidx.work.runtime.latest
  )
  flavorImplementation(
    libs.androidx.exifinterface.legacy,
    libs.androidx.exifinterface.latest
  )
  implementation(libs.androidx.webkit) // TGx101: WEB proxy, Android 5+ (the legacy flavor too)
  flavorImplementation(
    libs.androidx.biometric.legacy,
    libs.androidx.biometric.legacy,
    libs.androidx.biometric.legacy,
    libs.androidx.biometric.latest
  )
  Sdk.VARIANTS.values
    .filter {
      "sinceMarshmallowPreQ" in findExtraFolders(it)
    }
    .forEach {
      "${it.flavor}CompileOnly"(project(":stub:fingerprint"))
    }
  flavorImplementation(
    libs.androidx.palette.legacy,
    libs.androidx.palette.legacy,
    libs.androidx.palette.legacy,
    libs.androidx.palette.latest
  )
  implementation(libs.androidx.collection)
  implementation(libs.androidx.interpolator)
  // CameraX: https://developer.android.com/jetpack/androidx/releases/camera
  flavorImplementation(
    libs.androidx.camera.camera2.legacy,
    libs.androidx.camera.camera2.legacy,
    libs.androidx.camera.camera2.marshmallow,
    libs.androidx.camera.camera2.latest
  )
  flavorImplementation(
    libs.androidx.camera.video.legacy,
    libs.androidx.camera.video.legacy,
    libs.androidx.camera.video.marshmallow,
    libs.androidx.camera.video.latest
  )
  flavorImplementation(
    libs.androidx.camera.lifecycle.legacy,
    libs.androidx.camera.lifecycle.legacy,
    libs.androidx.camera.lifecycle.marshmallow,
    libs.androidx.camera.lifecycle.latest
  )
  flavorImplementation(
    libs.androidx.camera.view.legacy,
    libs.androidx.camera.view.legacy,
    libs.androidx.camera.view.marshmallow,
    libs.androidx.camera.view.latest
  )
  // Credential Manager: https://developer.android.com/jetpack/androidx/releases/credentials
  sinceNougatImplementation(libs.androidx.credentials.latest)
  sinceNougatImplementation(libs.androidx.credentials.play.services.auth.latest)
  // Google Play Services: https://developers.google.com/android/guides/releases
  flavorImplementation(
    libs.google.play.services.base.legacy,
    libs.google.play.services.base.lollipop,
    libs.google.play.services.base.marshmallow,
    libs.google.play.services.base.latest
  )
  flavorImplementation(
    libs.google.play.services.basement.legacy,
    libs.google.play.services.basement.lollipop,
    libs.google.play.services.basement.marshmallow,
    libs.google.play.services.basement.latest
  )
  // TGx101 (user 2026-11-20 «через три точки в плеере нужно добавить chromecast»): casting songs and videos to a TV
  flavorImplementation(
    libs.google.play.services.cast.framework.legacy,
    libs.google.play.services.cast.framework.lollipop,
    libs.google.play.services.cast.framework.marshmallow,
    libs.google.play.services.cast.framework.latest
  )
  flavorImplementation(
    libs.google.play.services.safetynet.legacy,
    libs.google.play.services.safetynet.latest
  )
  // ML Kit: https://developers.google.com/ml-kit/release-notes
  flavorImplementation(
    libs.google.play.services.mlkit.barcode.scanning.legacy,
    libs.google.play.services.mlkit.barcode.scanning.latest
  )
  flavorImplementation(
    libs.google.mlkit.language.id.legacy,
    libs.google.mlkit.language.id.latest
  )
  // TGx101: on-device translation (the «Google» translator option); language models are downloaded on first use
  flavorImplementation(
    libs.google.mlkit.translate.legacy,
    libs.google.mlkit.translate.latest
  )
  // Firebase: https://firebase.google.com/support/release-notes/android
  flavorImplementation(
    libs.google.firebase.messaging.legacy,
    libs.google.firebase.messaging.lollipop,
    libs.google.firebase.messaging.marshmallow, // TGx101: 26.0.2 wants Android 7 — the android6 build failed on it
    libs.google.firebase.messaging.latest
  ) {
    exclude(group = "com.google.firebase", module = "firebase-core")
    exclude(group = "com.google.firebase", module = "firebase-analytics")
    exclude(group = "com.google.firebase", module = "firebase-measurement-connector")
  }
  // Play Integrity: https://developer.android.com/google/play/integrity/reference/com/google/android/play/core/release-notes
  flavorImplementation(
    libs.google.play.integrity.legacy,
    libs.google.play.integrity.lollipop,
    libs.google.play.integrity.latest
  )
  // ReCaptcha: https://cloud.google.com/recaptcha/docs/release-notes
  flavorImplementation(
    libs.google.recaptcha.legacy,
    libs.google.recaptcha.lollipop,
    libs.google.recaptcha.marshmallow,
    libs.google.recaptcha.latest
  )
  // AndroidX/media: https://github.com/androidx/media/blob/release/RELEASENOTES.md
  flavorImplementation(
    libs.androidx.media.common.legacy,
    libs.androidx.media.common.lollipop,
    libs.androidx.media.common.latest
  )
  flavorImplementation(
    libs.androidx.media.transformer.legacy,
    libs.androidx.media.transformer.lollipop,
    libs.androidx.media.transformer.latest
  )
  flavorImplementation(
    libs.androidx.media.effect.legacy,
    libs.androidx.media.effect.lollipop,
    libs.androidx.media.effect.latest
  )
  flavorImplementation(
    libs.androidx.media.exoplayer.legacy,
    libs.androidx.media.exoplayer.lollipop,
    libs.androidx.media.exoplayer.latest
  )
  flavorImplementation(
    libs.androidx.media.exoplayer.hls.legacy,
    libs.androidx.media.exoplayer.hls.lollipop,
    libs.androidx.media.exoplayer.hls.latest
  )
  sinceMarshmallowImplementation(libs.androidx.media.inspector.latest)
  // Play In-App Updates: https://developer.android.com/reference/com/google/android/play/core/release-notes-in_app_updates
  implementation(libs.google.play.app.update)
  // Play Billing: https://developer.android.com/google/play/billing/release-notes
  sinceLollipopImplementation(
    libs.google.play.billing.lollipop,
    libs.google.play.billing.latest
  )
  // The Checker Framework: https://checkerframework.org/CHANGELOG.md
  compileOnly(libs.vkryl.annotation) // TGX 1826: annotations of generated code
  compileOnly(libs.annotations.checkerframework)
  // OkHttp: https://github.com/square/okhttp/blob/master/CHANGELOG.md
  flavorImplementation(
    libs.okhttp.legacy,
    libs.okhttp.latest
  )
  // ShortcutBadger: https://github.com/leolin310148/ShortcutBadger
  implementation(libs.shortcutbadger) {
    artifact { type = "aar" }
  }
  // ReLinker: https://github.com/KeepSafe/ReLinker/blob/master/CHANGELOG.md
  preMarshmallowImplementation(libs.relinker)
  // Konfetti: https://github.com/DanielMartinus/Konfetti/blob/main/README.md
  implementation(libs.konfetti)
  // Transcoder: https://github.com/natario1/Transcoder/blob/master/docs/_about/changelog.md
  legacyImplementation(libs.transcoder)

  // OSMDroid: https://github.com/osmdroid/osmdroid
  implementation(libs.osmdroid)
  // https://github.com/mikereedell/sunrisesunsetlib-java
  implementation(libs.sunriseSunsetCalculator)

  // ZXing: https://github.com/zxing/zxing/blob/master/CHANGES
  implementation(libs.google.zxing.core)

  // subsampling-scale-image-view: https://github.com/davemorrissey/subsampling-scale-image-view
  implementation(libs.subsamplingScaleImageView)

  // mp4parser: https://github.com/sannies/mp4parser/releases
  implementation(libs.mp4parser.isoparser)

  // Compiler warnings
  compileOnly(libs.annotations.errorprone)
  compileOnly(libs.annotations.j2objc)
  compileOnly(libs.androidx.room.latest)
  compileOnly(libs.annotations.jsr305)
  compileOnly(libs.annotations.kotlin)
}

if (!config.isExperimentalBuild) {
  apply(plugin = libs.plugins.google.services.get().pluginId)
  if (config.isHuaweiBuild) {
    apply(plugin = libs.huawei.agconnect.get().group)
  }
}