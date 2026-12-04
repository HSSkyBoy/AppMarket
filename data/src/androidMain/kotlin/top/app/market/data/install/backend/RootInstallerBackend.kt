package top.app.market.data.install.backend

import kotlinx.coroutines.CancellationException
import top.app.market.data.install.InstallPipelineException
import top.app.market.data.install.backend.root.RootBinderBridge
import top.app.market.domain.model.install.InstallFailureCode
import top.app.market.domain.model.installer.InstallerMode

internal class RootInstallerBackend(
    private val factory: PrivilegedPackageInstallerFactory,
    private val rootBridge: RootBinderBridge,
) : InstallerBackend {
    override val mode: InstallerMode = InstallerMode.ROOT

    override suspend fun open(callerPackageName: String): PackageInstallerAccess {
        val bridge = rootBridge.open()
        return try {
            factory.create(
                wrapBinder = bridge::wrap,
                callerPackageName = callerPackageName,
                closeAction = bridge::close,
            )
        } catch (error: CancellationException) {
            bridge.close()
            throw error
        } catch (error: InstallPipelineException) {
            bridge.close()
            throw error
        } catch (error: Throwable) {
            bridge.close()
            throw InstallPipelineException(
                InstallFailureCode.ROOT_UNAVAILABLE,
                error.message ?: "Root installer is unavailable",
                error,
            )
        }
    }
}
