# Ondato Android SDK

## Table of contents

* [Overview](#overview)
* [Getting logs](#getting-logs)
* [Customizing SDK](#customising-sdk)
* [Additional modules](#additional-modules)
* [SDK sizing](#sdk-sizing)
* [Support](#support)

---

## Overview

This SDK provides a drop-in set of screens and tools for Android applications to allow capturing of identity documents and face photos/live videos for the purpose of identity verification. The SDK offers a number of benefits to help you create the best onboarding/identity verification experience for your customers:

- Carefully designed UI to guide your customers through the entire photo/video-capturing process
- Modular design to help you seamlessly integrate the photo/video-capturing process into your application flow
- Advanced image quality detection technology to ensure the quality of the captured images meets the requirement of the Ondato identity verification process, guaranteeing the best success rate
- Direct image upload to the Ondato service, to simplify integration\*
- User verification with digital ID services which can be embedded into the identity verification process.

> [!IMPORTANT]
> The SDK is only responsible for capturing and uploading photos/videos. You still need to access the [Ondato API](https://ondato.atlassian.net/wiki/spaces/PUB/pages/2334359560/Customer+onboarding+KYC+mobile+SDK+integration) to create and manage checks as well as generating session IDs.

The SDK supports from Android 7.0 Nougat (API level 24) and above.

### 1. Adding the SDK dependencies

Add repository to project level build.gradle file:

```groovy
allprojects {
    repositories {
        jcenter()
        maven { url "https://raw.githubusercontent.com/ondato/ondato-sdk-android/main/repos/" }
        maven { url 'https://jitpack.io' }
    }
}
```

Add SDK dependency to module level build.gradle file:

```groovy
dependencies {
    implementation "com.kyc.ondato:sdk-core:3.7.0"
}
```

> [!IMPORTANT]
> Most, if not all configurations have automatic document capture enabled for identity verification flows inside internal systems **by default**, therefore having a core package only might not suffice for efficient SDK operation.
>
> To mitigate this, starting with version 3.5, there are two ways to integrate the SDK:
> 1. By using a combined (fused) library called `sdk`, which contains both `sdk-core` and `document-autoresolver` modules;
> 2. By implementing `sdk-core` and `document-autoresolver` modules separately.
>
> For the first case scenario, instead of
> ```groovy
> dependencies {
>    implementation "com.kyc.ondato:sdk-core:3.7.0"
> }
>```
> use the following:
>
> ```groovy
> dependencies {
>    implementation "com.kyc.ondato:sdk:3.7.0"
> }
> ```
>
> This ensures that you will have all the necessary modules without having to worry about integrating them separately - somewhat similar to bill of materials (BOM) but all the necessary libraries are combined into one. **You do not need to add either `sdk-core` or `document-autoresolver` packages if `sdk` package is used.**
>
> Alternatively, you can integrate `sdk-core` and `document-autoresolver` modules separately - see [automatic document capture section](#automatic-document-capture-module) for details.

#### 2. Setting up redirect schemes (for digital ID, optional)

For some services like authentication signing with digital ID, providing a manifest placeholder is important, otherwise the manifest merger will fail at compile time. By default, `${applicationId}.ondato-trinsic-android-redirect` as a callback scheme is used and no additional changes are required.

If your application ID contains underscores, however, you will need to configure a different prefix. Choose a unique prefix for each app and build variant that can be installed together. The manifest placeholder name has to be `redirectSchemeApplicationId` and it must be according to the URI scheme building rules defined by [RFC 3986](https://www.rfc-editor.org/info/rfc3986/#section-3.1). As an example, where `com.example.my.app` is your application ID:
```kotlin
android {
    defaultConfig {
        manifestPlaceholders["redirectSchemeApplicationId"] = "com.example.my.app"
    }
}
```
After this, declare `xmlns:tools="http://schemas.android.com/tools"` on your app manifest's `<manifest>` element and add the following activity inside `<application>`:

```xml
<activity
    android:name="com.ondato.sdk.ui.authentication.external.ExternalProviderCallbackActivity"
    android:exported="true"
    tools:node="replace">

    <meta-data
        android:name="com.ondato.sdk.redirectSchemeApplicationId"
        android:value="${redirectSchemeApplicationId}" />

    <intent-filter android:label="ondato-external-provider">
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />

        <data android:scheme="${redirectSchemeApplicationId}.ondato-trinsic-android-redirect" />
    </intent-filter>
</activity>
```

Both changes are required - setting the placeholder alone does not override the SDK's default.

> [!NOTE]
> If your application ID is compliant with [RFC 3986](https://www.rfc-editor.org/info/rfc3986/#section-3.1) and does not contain underscores, then this section **does not apply** for you.

### 3. Creating the SDK configuration

```kotlin
    val config = OndatoConfig.Builder()
        .setIdentityVerificationId("idvId") // should by generated by user and passed here
        .setLoggingLevel(Level.Info) // default is Level.Info
        .enableNetworkIssuesScreen(true) // default is true
        .disablePdfFileUploadForProofOfAddress(false) // default is false
        .setMode(OndatoConfig.Mode.TEST) //default is TEST
        .setLanguage(Language.English) // default is English
        .setSwitchPrimaryButtons(false) // default is false
        .setLoadingScreenProvider { CustomLoadingFragment() }
        .setDocumentSelectionScreenProvider { callback -> CustomDocumentSelectionFragment.newInstance(callback) }
        .setSuccessScreenProvider { callback -> CustomSuccessFragment.newInstance(callback) }
        .setLoadingScreenProvider { CustomLoadingScreenFragment.newInstance() }
        .setInstructionsScreenProvider { mode, callback -> CustomInstructionsFragment.newInstance(mode, callback) }
        .showComplianceTextDocSelect(false) // default is false
        .build()

```
> [!NOTE]
> In case Passive Liveness check is configured, please contact Ondato support team at [support@ondato.com](mailto:support@ondato.com) to check if your account is configured accordingly.


### 4. Starting the flow

There are two methods from the API that need to be called in order to start Ondato SDK:
- `.init(config)` - this initialises the SDK with the given `config`, which can be set as described in "creating the SDK configuration" block.
- `.startIdentification(context, resultListener)` - this launches the SDK itself with applied parameters from `init()` method. The `ResultListener` interface is needed to wrap the library result calls (either success or failure results).
> [!IMPORTANT]
> Take note that `.init()` and `.startIdentification()` methods **must be started in one, single atomic block**, otherwise unwanted behaviour could occur within the sessions.

```kotlin
Ondato.init(config)
Ondato.startIdentification(applicationContext, object : Ondato.ResultListener {
    override fun onSuccess(identificationId: String?) {
        //Success
    }

    override fun onFailure(identificationId: String?, error: OndatoError) {
        //Failure
    }
})
```

Congratulations! You have successfully started the flow.

---

## Getting logs

To get Ondato logs as `String`, use `Ondato.getLogs()`.

To set the proper logging level, you can use the `setLoggingLevel()` method, which is used when building the config. There are three levels of logging verbosity that you can set:
- `Error`: this will log only application crashes and unexpected behaviour from API calls or the flow itself.
- `Info`: this includes general operational messages such as SDK config parameters, setup parameters, build version, device details on which the verification is being run and similar. `Info` logging level also includes everything which is designed for `Error` level as well. **This is the default logging level, if not set explicitly**.
- `Debug`: this includes more detailed information useful for debugging, such as API call requests and responses, verification flow steps or device system actions. `Debug` logging level includes everything from `Info` and `Error` levels.

The logs generated by Ondato SDK will always have `OndatoSDK` as its log emitter type, so that the troubleshooting and retrieval of logs would be easier.

---

## Available failure statuses

`Ondato.ResultListener` contains two callbacks - one for success and one for failure cases. The `onFailure()` method also returns the following errors based on end user or other actions:

| Status name                  | Status message                                                              |
|------------------------------|-----------------------------------------------------------------------------|
| BAD_FLOW_SETUP               | “The setup has no steps or is misconfigured“                                |
| CONSENT_DECLINED             | “User has declined consent”                                                 |
| FAILURE_EXIT                 | “Process failed by rejection”                                               |
| INVALID_ID                   | “Invalid session ID or access token provided”                               |
| UNAUTHORIZED                 | “Session ID does not have access to this resource”                          |
| INTERNAL_SERVER_ERROR        | “Internal server error”                                                     |
| ABORTED                      | “User has aborted the process”                                              |
| SESSION_EXPIRED              | “Session has expired”                                                       |
| NFC_NOT_SUPPORTED            | “NFC is not supported in NFC mandatory or optional mode”                    |
| RECORDER_FAILURE             | “Screen recorder cannot be started on the device”                           |
| TOO_MANY_ATTEMPTS            | “Number of max attempts reached when trying to authenticate face”           |
| TOO_MANY_ATTEMPTS_DIGITAL_ID | “Number of max attempts reached when trying to pass digital identification” |
| NO_AVAILABLE_DOCUMENT_TYPES  | “The setup has no available document types”                                 |
| GENERIC                      | “Unknown error”                                                             |

---

## Customising SDK

### 1. Loading screen
You can override the default fragment used to show loading state by setting `.setLoadingScreenProvider()` when building config.

### 2. Success screen
You can define a custom success screen which is shown when the user data is successfully submitted. Set it using `.setSuccessScreenProvider()` and pass your `SuccessScreenProvider` implementation. When success screen is overridden, it is up to you to call the provided callback so that the process could continue.

### 3. Document selection screen
You can define a custom screen for selecting documents to capture. Set it using `.setDocumentSelectionScreenProvider()` and pass your `DocumentSelectionScreenProvider` implementation. When the document selection screen is overridden, it is up to you to call the provided callback so that the process could continue.

### 4. Document capture instructions screen
You can define a custom screen for displaying instructions to the user on how to capture a specific document. Set it using `.setInstructionsScreenProvider()` and pass your `InstructionsScreenProvider` implementation. When instructions screen is overridden, it is up to you to call the provided callback so that the process could continue.

### 5. Localisation
Ondato Android SDK already comes with out-of-the-box translations for the following locales:
- English (en) 🇬🇧
- Lithuanian (lt) 🇱🇹
- Albanian (sq) 🇦🇱
- Bulgarian (bg) 🇧🇬
- Catalan (ca) 🇪🇸
- Chinese (simplified) (zh) 🇨🇳
- Croatian (hr) 🇭🇷
- Czech (cs) 🇨🇿
- Danish (da) 🇩🇰
- Dutch (nl) 🇳🇱
- Estonian (et) 🇪🇪
- Finnish (fi) 🇫🇮
- French (fr) 🇫🇷
- German (de) 🇩🇪
- Greek (el) 🇬🇷
- Hungarian (hu) 🇭🇺
- Italian (it) 🇮🇹
- Korean (ko) 🇰🇷
- Latvian (lv) 🇱🇻
- Polish (pl) 🇵🇱
- Portuguese (Portugal) (pt-PT) 🇵🇹
- Portuguese (Brazil) (pt-BR) 🇧🇷
- Romanian (ro) 🇷🇴
- Russian (ru) 🇷🇺
- Slovak (sk) 🇸🇰
- Slovenian (sl) 🇸🇮
- Spanish (es) 🇪🇸
- Swedish (sv) 🇸🇪
- Thai (th) 🇹🇭
- Ukrainian (uk) 🇺🇦
- Vietnamese (vi) 🇻🇳

> [!TIP]
> You can also **provide your own translations** by overriding [Ondato's string keys](https://github.com/ondato/ondato-sdk-android/blob/main/strings/strings.xml) in your `strings.xml`.

### 6. Theme customisation

If you want a more granular customisation experience, you can use your own whitelabel JSON file, whose contents need to be provided via the `.setConfiguration(json: String)` method.
The SDK supports the following values inside the whitelabel JSON file:
```json
{
  // CORE STYLING
  "brand": {
    "colors": {
      "primaryColor": "#64749C", // Primary brand color - used in illustration and primary button

      "textColor": "#000000", // Text color for content
      "backgroundColor": "#FFFFFF", // Base background color for screens

      "danger": "#D04555", // Color for error states and messages
      "warning": "#F9BB42", // Color for warning elements
      "success": "#28865A", // Color for success elements

      "grey100": "", // Currently not used
      "grey200": "#F2F5F8", // Button Disabled state background, Text input readonly background
      "grey300": "", // Currently not used
      "grey400": "#BEC6D0", // Color for input element border color, also used in Text input
      "grey500": "#96A0AE", // Color for "Select card" icon, Proof of Address upload element border, Text input disabled state text color
      "grey600": "#6D7580", // Color for Proof of Address icon color, Text input Active state border
      "grey700": "#282B2F", // Color for feedback bar background color
      
      "statusBarColor": "#64749C", // Default: brand.colors.primaryColor
      "navigationBarColor": "#FFFFFF", // Default: brand.colors.backgroundColor

      "certificateColor": "#6D7580", // Type: String  |  Default: brand.colors.grey600
      "highlightedTextColor": "#64749C" // Type: String  |  Default: brand.colors.primaryColor
    },

    "baseComponentStyling": {
      "cornerRadius": 6.0, // Used for all input components (Buttons, Text inputs and other elements)
      "buttonPadding": { "top": 14, "bottom": 14, "left": 24, "right": 24 }, // Used for Primary and Secondary button paddings
      "borderWidth": 1.0 // Used for Secondary button, Text input, Selection button border
    },
    
    "typography": {
      "heading1": { 
        "fontSize": 24, 
        "fontWeight": 500, 
        "lineHeight": 32, 
        "alignment": "center", 
        "color": "#000000" // Type: String  |  Default: brand.colors.textColor
      },
      "heading2": { 
        "fontSize": 16, 
        "fontWeight": 500, 
        "lineHeight": 18, 
        "alignment": "center",
        "color": "#000000" // Type: String  |  Default: brand.colors.textColor
      },
      "body": { 
        "fontSize": 16, 
        "fontWeight": 400, 
        "lineHeight": 18, 
        "alignment": "center",
        "color": "#000000" // Type: String  |  Default: brand.colors.textColor
      },
      "list": { 
        "fontSize": 16, 
        "fontWeight": 400, 
        "lineHeight": 18,
        "color": "#000000" // Type: String  |  Default: brand.colors.textColor
      },
      "inputLabel": { 
        "fontSize": 16, 
        "fontWeight": 400, 
        "lineHeight": 18,
        "color": "#000000" // Type: String  |  Default: brand.colors.textColor
      },
      "button": { 
        "fontSize": 16, 
        "fontWeight": 500, 
        "lineHeight": 18,
        "color": "#000000" // Type: String  |  Default: brand.colors.textColor
      }
    }
  },

  // Primary and secondary button options
  "buttons": {
    "primary": {
      "base": {
        "cornerRadius": 6.0, // Default: brand.baseComponentStyling.cornerRadius
        "padding": { "top": 14, "bottom": 14, "left": 24, "right": 24 }, // Default: brand.baseComponentStyling.buttonPadding

        "fontSize": 16, // Type: Int  |   Default: typography.button.fontSize
        "fontWeight": 500, // Type: Int  |   Default: typography.button.fontWeight
        "lineHeight": 18, // Type: Int  |   Default: typography.button.lineHeight
        "showIcon": false // Type: Boolean
      },
      "normal": {
        "textColor": "#000000", // Type: String  |  Default: brand.colors.textColor
        "backgroundColor": "#64749C", // Type: String  |  Default: brand.colors.primaryColor
        "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
        "borderColor": "#64749C", // Type: String  |  Default: colors.primaryColor
        "iconColor": "#000000", // Type: String  |  Default: colors.textColor
        "opacity": 1.0 // Type: Float
      },
      "pressed": {
        "textColor": "#000000", // Type: String  |  Default: brand.colors.textColor
        "backgroundColor": "#64749C", // Type: String  |  Default: brand.colors.primaryColor
        "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
        "borderColor": "#64749c", // Type: String  |  Default: colors.primaryColor
        "iconColor": "#000000", // Type: String  |  Default: colors.textColor
        "opacity": 0.8 // Type: Float
      },
      "disabled": {
        "textColor": "#96A0AE", // Type: String  |  Default: brand.colors.grey500
        "backgroundColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
        "borderColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "iconColor": "#96A0AE", // Type: String  |  Default: brand.colors.grey500
        "opacity": 1.0 // Type: Float
      }
    },

    "secondary": {
      "base": {
        "cornerRadius": 6.0, // Default: brand.baseComponentStyling.cornerRadius
        "padding": { "top": 14, "bottom": 14, "left": 24, "right": 24 }, // Default: brand.baseComponentStyling.buttonPadding

        "fontSize": 16, // Type: Int  |   Default: typography.button.fontSize
        "fontWeight": 500, // Type: Int  |   Default: typography.button.fontWeight
        "lineHeight": 18, // Type: Int  |   Default: typography.button.lineHeight
        "showIcon": false // Type: Boolean
      },
      "normal": {
        "textColor": "#000000", // Type: String  |  Default: brand.colors.textColor
        "backgroundColor": "#FFFFFF", // Default -  colors.backgroundColor
        "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
        "borderColor": "#BEC6D0", // Type: String  |  Default: brand.colors.grey400
        "iconColor": "#000000", // Type: String  |  Default: brand.colors.textColor
        "opacity": 1.0 // Type: Float
      },
      "pressed": {
        "textColor": "#000000", // Type: String  |  Default: brand.colors.textColor
        "backgroundColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
        "borderColor": "#6D7580", // Type: String  |  Default: brand.colors.grey600
        "iconColor": "#000000", // Type: String  |  Default: brand.colors.textColor
        "opacity": 1.0 // Type: Float
      },
      "disabled": {
        "textColor": "#96A0AE", // Type: String  |  Default: brand.colors.grey500
        "backgroundColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
        "borderColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "iconColor": "#96A0AE", // Type: String  |  Default: brand.colors.grey500
        "opacity": 1.0 // Type: Float
      }
    },

    // Icon buttons (e.g. in proof-of-address upload screen) customisation
    "iconButton": {
      "base": {
        "cornerRadius": 6.0 // Default: brand.baseComponentStyling.cornerRadius
      },
      "normal": {
        "iconColor": "#000000", // Type: String  |  Default: brand.colors.textColor
        "backgroundColor": "#FFFFFF", // Type: String  |  Default: brand.colors.backgroundColor
        "borderColor": "#FFFFFF", // Type: String  |  Default: brand.colors.backgroundColor
        "borderWidth": 0.0 // Type: Float  |  Default: brand.baseComponentStyling.borderWidth
      },
      "pressed": {
        "iconColor": "#000000", // Type: String  |  Default: brand.colors.textColor
        "backgroundColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "borderColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "borderWidth": 0.0 // Type: Float  |  Default: brand.baseComponentStyling.borderWidth
      },
      "disabled": {
        "iconColor": "#96A0AE", // Type: String  |  Default: brand.colors.grey500
        "backgroundColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "borderColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "borderWidth": 0.0 // Type: Float  |  Default: brand.baseComponentStyling.borderWidth
      }
    },

    // Back and close navigation buttons customisation
    "navigationButton": {
      "base": {
        "cornerRadius": 6.0 // Default: brand.baseComponentStyling.cornerRadius
      },
      "normal": {
        "iconColor": "#000000", // Type: String  |  Default: brand.colors.textColor
        "backgroundColor": "#FFFFFF", // Type: String  |  Default: brand.colors.backgroundColor
        "borderColor": "#FFFFFF", // Type: String  |  Default: brand.colors.backgroundColor
        "borderWidth": 0.0 // Type: Float  |  Default: brand.baseComponentStyling.borderWidth
      },
      "pressed": {
        "iconColor": "#000000", // Type: String  |  Default: brand.colors.textColor
        "backgroundColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "borderColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "borderWidth": 0.0 // Type: Float  |  Default: brand.baseComponentStyling.borderWidth
      },
      "disabled": {
        "iconColor": "#96A0AE", // Type: String  |  Default: brand.colors.grey500
        "backgroundColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "borderColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
        "borderWidth": 0.0 // Type: Float  |  Default: bbrand.baseComponentStyling.borderWidth
      }
    }
  },

  // Customisation options for all text types in the SDK
  "textInput": {
    "base": {
      "cornerRadius": 6.0, // Type: Float  |   Default: brand.baseComponentStyling.cornerRadius
      "padding": { "top": 14, "bottom": 14, "left": 24, "right": 24 }, // Default: brand.baseComponentStyling.buttonPadding

      "fontSize": 16, // Type: Int  |   Default: typography.body.fontSize
      "fontWeight": 500, // Type: Int  |   Default: typography.body.fontWeight
      "lineHeight": 22, // Type: Int  |   Default: typography.body.lineHeight

      "placeholderTextColor": "#BEC6D0" //Type: String  |  Default: brand.colors.grey400
    },

    "normal": {
      "textColor": "#000000", // Type: String  |  Default: brand.colors.textColor
      "backgroundColor": "#FFFFFF", // Type: String  |   Default: brand.colors.backgroundColor
      "borderColor": "#96A0AE", // Type: String  |  Default: brand.colors.grey500
      "borderWidth": 1.0 // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
    },
    "selected": {
      "textColor": "#000000", // Type: String  |  Default: brand.colors.textColor
      "backgroundColor": "#FFFFFF", // Type: String  |   Default: brand.colors.backgroundColor
      "borderColor": "#6D7580", // Type: String  |  Default: brand.colors.grey600
      "borderWidth": 1.0 // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
    },
    "disabled": {
      "textColor": "#BEC6D0", // Type: String  |  Default: brand.colors.grey400
      "backgroundColor": "#FFFFFF", // Type: String  |  Default: brand.colors.backgroundColor
      "borderColor": "#BEC6D0", // Type: String  |  Default: brand.colors.grey400
      "borderWidth": 1.0 // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
    },
    "readOnly": {
      "textColor": "#6D7580", // Type: String  |  Default: brand.colors.grey600
      "backgroundColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
      "borderColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
      "borderWidth": 1.0 // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
    },
    "error": {
      "textColor": "#D04555", // Type: String  |  Default: brand.colors.danger
      "borderColor": "#D04555", // Type: String  |  Default: brand.colors.danger
      "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
      "backgroundColor": "#FFFFFF" // Type: String  |   Default: brand.colors.backgroundColor
    }
  },

  // Used for tinkering the document selection card UI
  "selectionCard": {
    "base": {
      "cornerRadius": 6.0, // Type: Float  |   Default: brand.baseComponentStyling.cornerRadius

      "fontSize": 16, // Type: Int  |   Default: typography.body.fontSize
      "fontWeight": 500, // Type: Int  |   Default: typography.body.fontWeight
      "lineHeight": 22 // Type: Int  |   Default: typography.body.lineHeight
    },
    "normal": {
      "textColor": "#000000", // Type: String  |  Default: brand.colors.textColor
      "backgroundColor": "#FFFFFF", // Type: String  |  Default: brand.colors.backgroundColor
      "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
      "borderColor": "#BEC6D0", // Type: String  |  Default: brand.colors.grey400
      "leftIconColor": "#96A0AE", // Type: String  |  Default: brand.colors.grey500
      "rightIconColor": "#000000" // Type: String  |  Default: brand.colors.textColor
    },
    "pressed": {
      "textColor": "#000000", // Type: String  |  Default: brand.colors.textColor
      "backgroundColor": "#F2F5F8", // Type: String  |   Default: brand.colors.grey200
      "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
      "borderColor": "#BEC6D0", // Type: String  |  Default: brand.colors.grey400
      "leftIconColor": "#96A0AE", // Type: String  |  Default: brand.colors.grey500
      "rightIconColor": "#000000" // Type: String  |  Default: brand.colors.textColor
    },
    "disabled": {
      "textColor": "#BEC6D0", // Type: String  |  Default: brand.colors.grey400
      "backgroundColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
      "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
      "borderColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
      "leftIconColor": "#BEC6D0", // Type: String  |  Default: brand.colors.grey400
      "rightIconColor": "#BEC6D0" // Type: String  |  Default: brand.colors.grey400
    }
  },

  // Used for changing the colour of the loading indicator
  "activityIndicator": {
    "color": "#64749C" // Type: String  |  Default: brand.colors.primaryColor
  },

  // Used for customising the face authorisation screen frame and feedback bar
  "faceScanUI": {
    "frame": {
      "borderColor": "#282B2F", // Type: String  |  Default: brand.colors.grey700
      "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
      "progressColor": "#64749C" // Type: String  |  Default: brand.colors.primaryColor
    },
    "feedbackBar": {
      "backgroundColor": "#282B2F", // Type: String  |  Default: brand.colors.grey700
      "textColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
      "cornerRadius": 6.0 // Type: Float  |   Default: brand.baseComponentStyling.cornerRadius
    }
  },

  // Used for customising the proof-of-address document upload screen
  "documentUploadConfiguration": {
    "borderColor": "#96A0AE", // Type: String  |  Default: brand.colors.grey500
    "borderWidth": 1.0, // Type: Float   |  Default: brand.baseComponentStyling.borderWidth
    "cornerRadius": 6.0, // Type: Float  |   Default: brand.baseComponentStyling.cornerRadius

    "fileDescriptionTextColor": "#96A0AE", // Type: String  |  Default: brand.colors.grey500
    "fileIconColor": "#6D7580", // Type: String  |  Default: brand.colors.grey600

    "uploadAreaBackgroundOpacity": 0,
    "uploadAreaBackgroundColor": "#FFFFFF" // Type: String  |  Default: brand.colors.backgroundColor
  },

  // Used for customising the camera overlay
  "cameraScreenConfiguration": {
    "backgroundColor": "#282B2F", // Type: String  |  Default: brand.colors.grey700
    "opacity": 0.5, //  Type: Float
    "cornerRadius": 6.0 // Type: Float  |   Default: brand.baseComponentStyling.cornerRadius
  },

  // Used for elements providing in-context information
  "tooltip": {
    "backgroundColor": "#282B2F", // Type: String  |  Default: brand.colors.grey700
    "textColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
    "cornerRadius": 6, // Type: Int  |   Default: brand.baseComponentStyling.cornerRadius
    "fontSize": 16, // Type: Int  |   Default: typography.body.fontSize
    "fontWeight": 500, // Type: Int  |   Default: typography.body.fontWeight
    "lineHeight": 22 // Type: Int  |   Default: typography.body.lineHeight 
  },

  // Used for the document auto-capture and face scanning
  "feedbackBar": {
    "backgroundColor": "#282B2F", // Type: String  |  Default: brand.colors.grey700
    "textColor": "#F2F5F8", // Type: String  |  Default: brand.colors.grey200
    "cornerRadius": 6 // Type: Int  |   Default: brand.baseComponentStyling.cornerRadius
    "fontSize": 16, // Type: Int  |   Default: typography.body.fontSize
    "fontWeight": 500, // Type: Int  |   Default: typography.body.fontWeight
    "lineHeight": 22 // Type: Int  |   Default: typography.body.lineHeight 
  },

  // Used for the various pop-ups
  "modalConfiguration": {
    "backgroundColor": "#FFFFFF", // Type: String  |  Default: brand.colors.backgroundColor
    "textColor": "#000000", // Type: String  |  Default: brand.colors.textColor
    "cornerRadius": 6.0, // Type: Float  |   Default: brand.baseComponentStyling.cornerRadius
    "backdropOpacity": 0.5 // Type: Float
  }
}
```
Note that all these values are optional - if any of the parameters mentioned in the whitelabel JSON file are not included inside it, then the SDK will use the default values for these UI components.

A more detailed customization document can be found [on this Confluence page](https://ondato.atlassian.net/wiki/spaces/PUB/pages/3092938754/Mobile+SDK+Whitelabeling).

### 7. Illustrations, icons, drawables

If you want to override specific illustrations, please add your illustration file into your Android project with the correct name, for example, if you want to override the triangle that is next to each bullet point in the `Please make sure` section, the file name of your illustration has to be `ondato_alert_triangle`.

> [!NOTE]
> Please note that if you are overriding your images with your own which are not vector drawables (e.g. JPG or PNG images) and using custom whitelabelling parameters, then for the overridden images use the "none" parameter in the whitelabel configuration. For example:
```json
{
  // If overriding navigational icons
  "navigationButtons": {
    "close": { "iconColor": "none" },
    "back": { "iconColor": "none" }
  },

  // If overriding images in the selection card
  "selectionCard": {
    "normal": {
      "leftIconColor": "none", // If the left image of the selection card is overridden
      "rightIconColor": "none" // If the right image (arrow) of the selection card is overridden
    },
    "pressed": {
      "leftIconColor": "none", // If the left image of the selection card is overridden
      "rightIconColor": "none" // If the right image (arrow) of the selection card is overridden
    },
    "disabled": {
      "leftIconColor": "none", // If the left image of the selection card is overridden
      "rightIconColor": "none" // If the right image (arrow) of the selection card is overridden
    }
  }
}
```

The list of overridable illustrations:

**Standard drawable (`/res/drawable`):**

| File name                    | description                                                                                     |
|------------------------------|-------------------------------------------------------------------------------------------------|
| ondato_alert_triangle        | Triangle next to `Please make sure` bullet points                                               |
| ondato_ic_close              | Close navigation icon in navigation top bar                                                     |
| ondato_ic_back               | Back arrow in navigation top bar                                                                |
| ondato_ic_interrupted        | "X" shaped icon shown on an interruption screen                                                 |
| ondato_ic_camera             | Camera icon next to a primary/secondary button text                                             |
| ondato_arrow_right_circle    | Document selection screen circled right arrow icon next to the document type                    |
| ondato_ic_passport           | Document selection screen passport type icon                                                    |
| ondato_ic_id                 | Document selection screen ID card type icon                                                     |
| ondato_ic_driving_license    | Document selection screen driving license type icon                                             |
| ondato_ic_residence_permit   | Document selection screen residence permit type icon                                            |
| ondato_ic_success_new        | Generic checkmark icon used for identification success and other success action related screens |
| ondato_ic_error              | Generic "X" shaped error icon used for identification failure and other error screens           |
| ondato_ic_upload_icon        | Proof-of-Address file upload icon                                                               |
| ondato_ic_uploaded_file_icon | Proof-of-Address file upload icon when the file is selected for upload by the user              |

**Lottie (`/res/raw`):**

| File name                     | Description                                                                                                                                                                      |
|-------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| passport_main_page            | Used in document capture instructions screen when a passport is selected                                                                                                         |
| id_front                      | Used in document capture instructions screen when an ID card is selected and its front side needs to be captured                                                                 |
| id_back                       | Used in document capture instructions screen when an ID card is selected and its back side needs to be captured. Also used for residence permit back side capturing instructions |
| residence_permit              | Used in document capture instructions screen when a residence permit is selected and its front side needs to be captured                                                         |
| driving_license               | Used in document capture instructions screen when an driving license is selected and its front side needs to be captured                                                         |
| document_back                 | Used in document capture instructions screen when an driving license is selected and its back side needs to be captured                                                          |
| face_capture                  | Used in instructions screen when the user needs to perform a face authentication                                                                                                 |
| face_with_document            | Used in document capture instructions screen when the user needs to capture own face with a document next to it                                                                  |
| proof_of_address              | Used in document capture instructions screen when a proof-of-address is selected                                                                                                 |
| uncertain_age                 | Used in age verification flows when the first try of verifying user's age is unsuccessful                                                                                        |
| document_card_front_animation | Camera animation inside the frame when an ID card/driving license/residence permit front side needs to be captured                                                               |
| document_card_back_animation  | Camera animation inside the frame when an ID card/driving license/residence permit back side needs to be captured                                                                |
| passport_main_page_animation  | Camera animation inside the frame when a passport needs to be captured                                                                                                           |
| selfie_and_document           | Camera animation inside the frame when a user selfie with a document needs to be captured                                                                                        |
| waiting_page_animation        | Animation shown in the identification waiting screen                                                                                                                             |
| small_spinner                 | Animated bullet points shown in the identification waiting screen                                                                                                                |
| camera_permissions            | Used in camera permission warning screen, when the user denies the permission                                                                                                    |
| microphone_permissions        | Used in microphone permission warning screen, when the user denies the permission                                                                                                |
| rotate_device_to_vertical     | Animation shown when the user's device is in landscape mode                                                                                                                      |
| modal_question                | Used in confirmation pop-up (question mark icon) when denying terms and conditions                                                                                               |
| session_expiration            | Used in session ending pop-up (wall clock icon) when the user nears the end of the session time                                                                                  |

### 8. Custom fonts

Fonts can be set with your own provided resource files from `res/font` folder through the config builder method `setCustomFonts()`. Each of the parameters are optional, meaning that if there are some values not provided to the builder method, it will default to Arial font.
The fonts can different according to the text types:
- Titles (h1 level)
- Subtitles (h2 level)
- Lists
- Input labels (for textfields)
- Button texts
- All other text (body level)

---

## Additional modules

In case where the core package is not enough for your app needs, there are additional modules that you can integrate and use within your app. Note that these packages cannot work as standalone, that is, they have to go together with the `sdk-core` package.

### NFC module
If your identification configuration has NFC enabled and can be used in your flows, then add the `nfc-reader` module next to the `sdk-core` in your module level `build.gradle` file:

```groovy
dependencies {
    implementation "com.kyc.ondato:sdk-core:3.7.0"
    implementation "com.kyc.ondato:nfc-reader:3.7.0"
}
```

This will allow you to utilise the NFC tag scanning technology in end user devices, provided that these devices support NFC.

Currently, only passports and ID cards can be scanned with NFC - other types of documents, even if they have NFC chips with them, cannot have their chips scanned. However, this is subject to change in further releases of the SDK.

If the end user's device does not support NFC or the end user willingly does not enable it but you still want the user to have their documents scanned with NFC, then the identification flow will not succeed, although this process can be skipped depending on your account configuration settings.

### Screen recorder module
If your identification configuration has screen recording enabled and can be used in your flows, then add the `screen-recorder` module next to the `sdk-core` in your module level `build.gradle` file:

```groovy
dependencies {
    implementation "com.kyc.ondato:sdk-core:3.7.0"
    implementation "com.kyc.ondato:screen-recorder:3.7.0"
}
```

This will let you capture and record the user's actions on the device in order to prevent fraudulent user activity when trying to pass the identification process.

> [!IMPORTANT]
> Note that the user can reject the screen recording permission, since this is a [permission requirement coming with Android 10](https://source.android.com/docs/core/permissions/restricted-screen-reading), and if the user decides not to allow the SDK to record the device, then the identification will fail.

The screen recorder records all the actions performed on the device when the identification is in progress, i.e. when SDK is active within your app. The actions recorded can be either inside the app or outside of it, and the recorder captures audio and screen video of the device. Once the identification steps are completed, the recorder stops recording and produces a video for submission and review.
If you have concerns regarding end user privacy when using this feature, please contact Ondato support team at [support@ondato.com](mailto:support@ondato.com) for further guidance.

### Automatic document capture module
If your identification configuration has document autocapture enabled and can be used in your flows, then add the `document-autoresolver` module next to the `sdk-core` in your module level `build.gradle` file:

```groovy
dependencies {
    implementation "com.kyc.ondato:sdk-core:3.7.0"
    implementation "com.kyc.ondato:document-autoresolver:3.7.0"
}
```

By adding this dependency you will be able to use ML-based document recognition and capturing algorithms, increasing the identification success rates and creates less hassle than capturing document images themselves manually.

Automatic document capture is valid for all types of documents, although proof-of-address documents cannot be captured automatically as of the current version (v.3.7.0).

> [!WARNING]
> In most of the cases, the automatic document capture inside the flow setup configuration **is enabled by default**, so this module is necessary if you want to avoid runtime crashes which indicates that the SDK was improperly set up, i.e. it had missing modules. Please consult with the Ondato support team at [support@ondato.com](mailto:support@ondato.com) to check if your account has this configuration enabled or disabled.

---

## SDK sizing
The package size can differ, depending on which version of the SDK you are using, but for most cases, it stays under a similar package size.

| Module                | Size     |
|-----------------------|----------|
| sdk-core              | 3.1 MB   |
| document-autoresolver | 5.6 MB   |
| nfc-reader            | 0.618 MB |
| screen-recorder       | 0.080 MB |

Using AABs, enabling code minification and resource shrinking on your own app can greatly reduce the overall package size, therefore, the declared numbers here can actually be lower for the final result when you are publishing your app.

---

## Support

For any questions, queries or additional information please contact Ondato support team at [support@ondato.com](mailto:support@ondato.com) and the support team will get back to you as soon as possible.

You can also find publicly available documentation about Ondato products including the SDK at the Confluence page. For more technical troubleshooting and guidance, have a look at the [repository wiki](https://github.com/ondato/ondato-sdk-android/wiki).

We recommend to have the latest SDK version integrated within your apps so that you could get the newest features, performance improvements, bugfixes and more. You can subscribe to the SDK releases on Github so that you could be notified when a new release has been published and what changes it includes.

## Previous major versions

If you still want to reach version 2 of the documentation, please refer to the [README file here](https://github.com/ondato/ondato-sdk-android/blob/main/v2/README.md).