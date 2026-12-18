package de.rogallab.mobile.domain

// Eine geplante Probefahrt muss in der Zukunft beginnen.
class StartInPastException :
   Exception("The start of a planned test drive must be in the future.")
