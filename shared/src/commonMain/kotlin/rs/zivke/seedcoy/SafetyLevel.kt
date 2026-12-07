// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 zivke

package rs.zivke.seedcoy

/**
 * How careful the user wants to be (SAFETY-LEVELS.md, from SeedTag). Chosen at the top of *Before you start* on the
 * start page; it decides which advice the checklist, the password step and the masked result's next steps give, and
 * nothing else: Seedcoy masks and unmasks the same way at every level and never blocks anything (the one other
 * effect: from Paranoid on, a password of BIP39 words is rated as made with coins or dice). Never stored: the next
 * run starts at [DEFAULT]. It never hides a warning about a live problem (the banners).
 */
internal enum class SafetyLevel(val title: String, val summary: String) {
    Basic(
        "Basic",
        "Its advice guards against a found masked phrase, a forgotten password, a mistake in what you wrote and a dead " +
            "phone. Assumes this phone and Seedcoy are trustworthy.",
    ),
    Careful(
        "Careful",
        "Its advice also guards against snooping apps on this phone and people around you. Assumes Seedcoy is genuine.",
    ),
    Paranoid(
        "Paranoid",
        "Its advice also guards against a fake or tampered Seedcoy and a password the app could have rigged. Assumes " +
            "your computer can be kept offline.",
    ),
    Maximum(
        "Maximum",
        "Its advice also guards against losing a whole place (fire, flood), Seedcoy disappearing, and mistakes noticed " +
            "only years later. Assumes you'll rehearse the recovery.",
    );

    /** Whether [step] is part of this level. */
    fun has(step: SafetyStep): Boolean = this >= step.from && this <= step.until

    /** This level's steps, in the order of SAFETY-LEVELS.md's table. */
    val steps: List<SafetyStep> get() = SafetyStep.entries.filter(::has)

    companion object {
        val DEFAULT = Basic
    }
}

/**
 * One row of SAFETY-LEVELS.md's table, in its order (a test reads the table): the lowest level it's part of and, for
 * the one a higher level does differently ([REPLACED]), the highest.
 */
internal enum class SafetyStep(val from: SafetyLevel, val until: SafetyLevel = SafetyLevel.Maximum) {
    // Before you start
    OfficialRelease(SafetyLevel.Basic),
    CheckCertificate(SafetyLevel.Careful),
    ReproduceBuild(SafetyLevel.Paranoid),
    Offline(SafetyLevel.Basic),
    Private(SafetyLevel.Careful),
    FewerApps(SafetyLevel.Careful),
    SparePhone(SafetyLevel.Paranoid),
    NeverOnline(SafetyLevel.Maximum),
    RestartAfter(SafetyLevel.Careful),

    // Password
    SuggestedPassword(SafetyLevel.Basic, SafetyLevel.Careful),
    OwnPassword(SafetyLevel.Paranoid),
    TwoWrittenCopies(SafetyLevel.Basic),
    CopiesApart(SafetyLevel.Paranoid),

    // The masked phrase
    CheckWhatIWrote(SafetyLevel.Basic),
    UnmaskAndCompare(SafetyLevel.Careful),
    Decoy(SafetyLevel.Careful),
    SeedcoyPyUnmask(SafetyLevel.Paranoid),
    TwoMaskedCopies(SafetyLevel.Maximum),

    // Storing
    RealCopiesDestroyed(SafetyLevel.Basic),
    HeirSheet(SafetyLevel.Careful),
    ToolOnTwoMedia(SafetyLevel.Paranoid),

    // Later
    YearlyCheck(SafetyLevel.Paranoid),
    RecoveryDrill(SafetyLevel.Maximum);

    companion object {
        /** The steps a higher level does differently, and what it does instead. */
        val REPLACED = mapOf(SuggestedPassword to OwnPassword)
    }
}
