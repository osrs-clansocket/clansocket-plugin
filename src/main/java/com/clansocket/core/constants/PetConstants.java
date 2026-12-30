/*
 * SPDX-FileCopyrightText: 2026 Smoke (Smoked today) <https://github.com/Varietyz>
 * SPDX-License-Identifier: BSD-2-Clause
 */
package com.clansocket.core.constants;

import java.util.Set;

import net.runelite.api.gameval.ItemID;

public final class PetConstants
{
	public static final String PET_FOLLOWING = "You have a funny feeling like you're being followed";
	public static final String PET_SNEAKING = "You feel something weird sneaking into your backpack";
	public static final String PET_BAGGED = "You have a funny feeling like you would have been followed";
	public static final String UNTRADEABLE_DROP_PREFIX = "Untradeable drop: ";

	public static final String TRIGGER_FOLLOWING = "FOLLOWING";
	public static final String TRIGGER_SNEAKING = "SNEAKING";
	public static final String TRIGGER_BAGGED = "BAGGED";

	public static final int PET_PENDING_TIMEOUT_TICKS = 3;

	private static final Set<Integer> PET_IDS = Set.of(ItemID.ABYSSALSIRE_PET, ItemID.HYDRAPET, ItemID.CALLISTO_PET,
	        ItemID.HELL_PET, ItemID.CHAOSELEPET, ItemID.SARADOMINPET, ItemID.COREPET, ItemID.PRIMEPET,
	        ItemID.SUPREMEPET, ItemID.REXPET, ItemID.JAD_PET, ItemID.BANDOSPET, ItemID.MOLEPET, ItemID.DAWNPET,
	        ItemID.INFERNOPET, ItemID.KQPET_WALKING, ItemID.KBDPET, ItemID.KRAKENPET, ItemID.ARMADYLPET,
	        ItemID.ZAMORAKPET, ItemID.SCORPIA_PET, ItemID.SKOTIZOPET, ItemID.SMOKEPET, ItemID.VENENATIS_PET,
	        ItemID.VETION_PET, ItemID.VORKATHPET, ItemID.PHOENIXPET, ItemID.SNAKEPET, ItemID.OLMPET, ItemID.VERZIKPET,
	        ItemID.BLOODHOUND_PET, ItemID.PENANCEPET, ItemID.SKILLPETFISH, ItemID.SKILLPETMINING, ItemID.SKILLPETWC,
	        ItemID.SKILLPETHUNTER_GREY, ItemID.SKILLPETAGILITY, ItemID.SKILLPETFARMING, ItemID.SKILLPETTHIEVING,
	        ItemID.SKILLPETRUNECRAFTING_FIRE, ItemID.HERBIBOARPET, ItemID.CHOMPYBIRD_PET, ItemID.SARACHNISPET,
	        ItemID.ZALCANOPET, ItemID.GAUNTLETPET, ItemID.NIGHTMAREPET, ItemID.SOULWARSPET_BLUE, ItemID.TEMPOROSSPET,
	        ItemID.NEXPET, ItemID.ABYSSALPET);

	private PetConstants() {
	}

	public static boolean isPet(final int itemId)
	{
		return PET_IDS.contains(itemId);
	}

	public static Set<Integer> allIds()
	{
		return PET_IDS;
	}
}
