// SimInfoModule.swift
// Add this file to your iOS app target in Xcode (see steps below)

import Foundation
import CoreTelephony
import React

@objc(SimInfoModule)
class SimInfoModule: RCTEventEmitter {
  private let networkInfo = CTTelephonyNetworkInfo()
  private var hasListeners = false

  // React Native: do not force main queue unless needed
  @objc
  override static func requiresMainQueueSetup() -> Bool {
    return false
  }

  // Events exposed to JS
  @objc
  override func supportedEvents() -> [String]! {
    return ["CarrierInfoDidChange"]
  }

  override func startObserving() {
    hasListeners = true
    if #available(iOS 12.0, *) {
      networkInfo.serviceSubscriberCellularProvidersDidUpdateNotifier = { [weak self] (serviceId) in
        guard let self = self else { return }
        if self.hasListeners {
          self.sendEvent(withName: "CarrierInfoDidChange", body: self.buildCarrierInfo())
        }
      }
    } else {
      // older iOS: observe legacy notifications if needed
      NotificationCenter.default.addObserver(self,
                                             selector: #selector(carrierChanged),
                                             name: .CTServiceRadioAccessTechnologyDidChange,
                                             object: nil)
    }
  }

  override func stopObserving() {
    hasListeners = false
    if #available(iOS 12.0, *) {
      networkInfo.serviceSubscriberCellularProvidersDidUpdateNotifier = nil
    } else {
      NotificationCenter.default.removeObserver(self)
    }
  }

  @objc private func carrierChanged() {
    if hasListeners {
      sendEvent(withName: "CarrierInfoDidChange", body: buildCarrierInfo())
    }
  }

  // Promise-based method exported to JS
  // JS usage: await NativeModules.SimInfoModule.getCarrierInfo()
  @objc
  func getCarrierInfo(_ resolve: @escaping RCTPromiseResolveBlock,
                      rejecter reject: @escaping RCTPromiseRejectBlock) {
    resolve(buildCarrierInfo())
  }

  private func buildCarrierInfo() -> [String: Any] {
    var result: [String: Any] = [:]

    if #available(iOS 12.0, *) {
      // Dual-SIM capable API: dictionary keyed by service identifier
      if let providers = networkInfo.serviceSubscriberCellularProviders {
        var carriers: [String: Any] = [:]
        for (serviceId, carrier) in providers {
          carriers[serviceId] = [
            "carrierName": carrier.carrierName ?? NSNull(),
            "isoCountryCode": carrier.isoCountryCode ?? NSNull(),
            "mobileCountryCode": carrier.mobileCountryCode ?? NSNull(),
            "mobileNetworkCode": carrier.mobileNetworkCode ?? NSNull(),
            "allowsVOIP": carrier.allowsVOIP
          ]
        }
        result["carriers"] = carriers
      } else {
        result["carriers"] = [:]
      }

      if let radioTechs = networkInfo.serviceCurrentRadioAccessTechnology {
        var techs: [String: Any] = [:]
        for (serviceId, tech) in radioTechs {
          techs[serviceId] = readableRadioAccessTechnology(tech)
        }
        result["radioAccessTechnology"] = techs
      } else {
        result["radioAccessTechnology"] = [:]
      }

    } else {
      // iOS < 12 fallback (single-provider)
      if let carrier = networkInfo.subscriberCellularProvider {
        result["carriers"] = [
          "default": [
            "carrierName": carrier.carrierName ?? NSNull(),
            "isoCountryCode": carrier.isoCountryCode ?? NSNull(),
            "mobileCountryCode": carrier.mobileCountryCode ?? NSNull(),
            "mobileNetworkCode": carrier.mobileNetworkCode ?? NSNull(),
            "allowsVOIP": carrier.allowsVOIP
          ]
        ]
      } else {
        result["carriers"] = [:]
      }

      if let tech = networkInfo.currentRadioAccessTechnology {
        result["radioAccessTechnology"] = ["default": readableRadioAccessTechnology(tech)]
      } else {
        result["radioAccessTechnology"] = [:]
      }
    }

    return result
  }

  private func readableRadioAccessTechnology(_ tech: String) -> String {
    // Map the CTRadioAccessTechnology* constants to human readable
    switch tech {
    case CTRadioAccessTechnologyGPRS: return "GPRS"
    case CTRadioAccessTechnologyEdge: return "EDGE"
    case CTRadioAccessTechnologyWCDMA: return "WCDMA"
    case CTRadioAccessTechnologyHSDPA: return "HSDPA"
    case CTRadioAccessTechnologyHSUPA: return "HSUPA"
    case CTRadioAccessTechnologyCDMA1x: return "CDMA1x"
    case CTRadioAccessTechnologyCDMAEVDORev0: return "CDMA EV-DO Rev.0"
    case CTRadioAccessTechnologyCDMAEVDORevA: return "CDMA EV-DO Rev.A"
    case CTRadioAccessTechnologyCDMAEVDORevB: return "CDMA EV-DO Rev.B"
    case CTRadioAccessTechnologyeHRPD: return "eHRPD"
    case CTRadioAccessTechnologyLTE: return "LTE"
    // 5G constants may vary by iOS version; handle generically
    default:
      if tech.contains("NR") { return "NR (5G)" }
      return tech
    }
  }
}
