import { Capacitor } from "@capacitor/core"
import { capacitorConnectionService } from "./capacitor/network-diagnostics"
import { webConnectionService } from "./web/connection"

export const connection =
  Capacitor.getPlatform() === "android" ? capacitorConnectionService : webConnectionService
