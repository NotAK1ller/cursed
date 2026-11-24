package com.example.cursedshenanigans;

/** First-person arm poses the server can ask the client to play. */
public enum AnimPose {
	/** A quick forward jab with the right hand. */
	PUNCH,
	/** Hand raised and held out, shaking slightly while an orb charges. */
	CHARGE,
	/** The hand snaps forward and recoils as an orb is released. */
	FIRE,
	/** A downward chop, used for kicks and slams. */
	SLAM
}
