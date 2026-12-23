package com.vlsm.planner.data

import android.content.res.Resources
import com.vlsm.planner.R

/**
 * Fournit les textes localisés du moteur VLSM depuis les ressources Android.
 * Une instance par calcul : la langue suivie est celle de la configuration
 * courante de l'application (changements de langue par application inclus).
 */
object VlsmTextsProvider {

    fun from(resources: Resources): VlsmCalculator.VlsmTexts =
        VlsmCalculator.VlsmTexts(
            invalidCidr = { resources.getString(R.string.err_invalid_cidr) },
            notAligned = { prefix, firstValid ->
                resources.getString(R.string.err_not_aligned, prefix, firstValid)
            },
            noSubnets = { resources.getString(R.string.err_no_subnets) },
            minOneHost = { resources.getString(R.string.err_min_one_host) },
            nameRequired = { resources.getString(R.string.err_name_required) },
            overflowTooBig = { name, hosts, blockPrefix ->
                resources.getString(R.string.err_overflow_too_big, name, hosts, blockPrefix)
            },
            overflowCapacity = { blockAddresses, needed ->
                resources.getString(R.string.err_overflow_capacity, blockAddresses, needed)
            },
            step1Title = { resources.getString(R.string.step1_title) },
            step1Detail = { order -> resources.getString(R.string.step1_detail, order) },
            step2Title = { resources.getString(R.string.step2_title) },
            step2Detail = { blockLines -> resources.getString(R.string.step2_detail_intro, blockLines) },
            step2BlockLine = { name, hosts, bits, addresses ->
                resources.getString(R.string.step2_block_line, name, hosts, bits, addresses)
            },
            step3Title = { resources.getString(R.string.step3_title) },
            step3Detail = { baseIp, lastAllocated ->
                resources.getString(R.string.step3_detail, baseIp, lastAllocated)
            }
        )
}
