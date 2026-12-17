package id.rflihmmm.sakura.platform

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfURL
import platform.Foundation.writeToURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.UniformTypeIdentifiers.UTTypePlainText
import platform.darwin.NSObject

class IosBackupFileController : BackupFileController {
    private var activeDelegate: NSObject? = null

    @OptIn(ExperimentalForeignApi::class)
    override fun exportBackupFile(
        suggestedFileName: String,
        content: String,
        onResult: (Result<Unit>) -> Unit,
    ) {
        val rootVc = topViewController()
        if (rootVc == null) {
            onResult(Result.failure(IllegalStateException("No active view controller")))
            return
        }
        val tempPath = NSTemporaryDirectory() + suggestedFileName
        val tempUrl = NSURL.fileURLWithPath(tempPath)
        val nsString = NSString.create(string = content)
        val wrote = nsString.writeToURL(
            url = tempUrl,
            atomically = true,
            encoding = NSUTF8StringEncoding,
            error = null,
        )
        if (!wrote) {
            onResult(Result.failure(IllegalStateException("Failed to prepare temporary backup file")))
            return
        }

        val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(
                controller: UIDocumentPickerViewController,
                didPickDocumentsAtURLs: List<*>,
            ) {
                activeDelegate = null
                onResult(Result.success(Unit))
            }

            override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                activeDelegate = null
                onResult(Result.failure(IllegalStateException("Cancelled")))
            }
        }
        activeDelegate = delegate

        val picker = UIDocumentPickerViewController(forExportingURLs = listOf(tempUrl), asCopy = true)
        picker.delegate = delegate
        rootVc.presentViewController(picker, animated = true, completion = null)
    }

    override fun pickBackupFileForRestore(
        onResult: (Result<String?>) -> Unit,
    ) {
        val rootVc = topViewController()
        if (rootVc == null) {
            onResult(Result.failure(IllegalStateException("No active view controller")))
            return
        }

        val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
            @OptIn(ExperimentalForeignApi::class)
            override fun documentPicker(
                controller: UIDocumentPickerViewController,
                didPickDocumentsAtURLs: List<*>,
            ) {
                activeDelegate = null
                val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                if (url == null) {
                    onResult(Result.success(null))
                    return
                }
                val accessed = url.startAccessingSecurityScopedResource()
                val text = try {
                    NSString.stringWithContentsOfURL(url, encoding = NSUTF8StringEncoding, error = null)
                } finally {
                    if (accessed) url.stopAccessingSecurityScopedResource()
                }
                if (text != null) {
                    onResult(Result.success(text))
                } else {
                    onResult(Result.failure(IllegalStateException("Unable to read selected backup file")))
                }
            }

            override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                activeDelegate = null
                onResult(Result.success(null))
            }
        }
        activeDelegate = delegate

        val picker = UIDocumentPickerViewController(
            forOpeningContentTypes = listOf(UTTypeJSON, UTTypePlainText),
            asCopy = true,
        )
        picker.allowsMultipleSelection = false
        picker.delegate = delegate
        rootVc.presentViewController(picker, animated = true, completion = null)
    }

    private fun topViewController(): UIViewController? {
        var vc = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (vc?.presentedViewController != null) {
            vc = vc.presentedViewController
        }
        return vc
    }
}
