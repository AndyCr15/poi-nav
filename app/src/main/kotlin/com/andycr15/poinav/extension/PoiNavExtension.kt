package com.andycr15.poinav.extension

import com.andycr15.poinav.BuildConfig
import com.andycr15.poinav.ride.KarooRideClient
import com.andycr15.poinav.ride.PoiNavRide
import io.hammerhead.karooext.extension.DataTypeImpl
import io.hammerhead.karooext.extension.KarooExtension

class PoiNavExtension : KarooExtension("poi-nav", BuildConfig.VERSION_NAME) {
    override val types: List<DataTypeImpl> = listOf(
        NextPoiDataType(extension),
        NextPoiEtaDataType(extension),
    )

    private var karooRide: KarooRideClient? = null

    override fun onCreate() {
        super.onCreate()
        karooRide = KarooRideClient(this, PoiNavRide.store).also {
            it.start()
            PoiNavRide.client = it
        }
    }

    override fun onDestroy() {
        if (PoiNavRide.client === karooRide) {
            PoiNavRide.client = null
        }
        karooRide?.stop()
        karooRide = null
        super.onDestroy()
    }
}
