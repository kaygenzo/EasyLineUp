/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.domain.usecases.exceptions

class NameEmptyException : Exception()

/** A lineup can't be saved without a name and a tournament: says which are missing, both may. */
class LineupIncompleteException(
    val nameMissing: Boolean,
    val tournamentMissing: Boolean
) : Exception()

class TournamentNameEmptyException : Exception()
class TournamentEndBeforeStartException : Exception()
class NeedAssignPitcherFirstException : Exception()
class NotExistingPlayerException : Exception()
class NeedAssignBothPlayersException : Exception()
class SamePlayerException : Exception()
class FirstPositionEmptyException : Exception()
class InvalidEmailException : Exception()
class InvalidPhoneException : Exception()
class AlreadyExistingTournamentException : Exception()
class TournamentMapNotFoundException : Exception()
class AddressNotFoundException : Exception()
class NoTeamsLeftException : Exception()
class NoCurrentTeamException : Exception()
class ImageCopyException : Exception()
