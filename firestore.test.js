const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const DATABASE_ID = "ai-studio-android-tictacto-1419c7f9-0c80-4ee9-afa2-358371160bb0";
const PROJECT_ID = "demo-no-project";
const rules = fs.readFileSync("firestore.rules", "utf8");

function pastTs(offsetMs = 1500) {
  return new Date(Date.now() - offsetMs);
}

function futureTs() {
  return new Date(Date.now() + 60 * 60 * 1000);
}

async function createEnv() {
  const env = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: "127.0.0.1",
      port: 8085,
      databaseId: DATABASE_ID,
      rules,
    },
  });
  await env.clearFirestore();
  return env;
}

function validProfile(overrides = {}) {
  const now = pastTs();
  return {
    displayName: "Minh Nguyen",
    photoUrl: "https://example.com/avatar.png",
    onlineWins: 3,
    onlineDraws: 1,
    onlineLosses: 2,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validMatch(overrides = {}) {
  const now = pastTs();
  return {
    categoryName: "VS_AI",
    difficultyName: "OPTIMAL",
    humanSymbol: "X",
    firstPlayer: "X",
    outcomeName: "WIN_X",
    moveCount: 5,
    durationSeconds: 18,
    boardSnapshot: "XXXOO....",
    winningLine: "0,1,2",
    playedAtMillis: 1734750000000,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validWaitingRoom(hostUid = "alice", overrides = {}) {
  const now = pastTs();
  return {
    hostUid,
    hostName: "Alice",
    publicRoom: true,
    status: "waiting",
    board: ".........",
    currentTurn: "X",
    outcome: "PLAYING",
    moveCount: 0,
    memberUids: [hostUid],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Public profile: owner writes, other signed-in user reads, unauth/list/cross-write/PII blocked", async () => {
  const env = await createEnv();
  try {
    const alice = env.authenticatedContext("alice").firestore();
    const bob = env.authenticatedContext("bob").firestore();
    const unauth = env.unauthenticatedContext().firestore();

    await assertSucceeds(alice.doc("users/alice/public/profile").set(validProfile()));
    await assertSucceeds(bob.doc("users/alice/public/profile").get());
    await assertFails(unauth.doc("users/alice/public/profile").get());
    await assertFails(bob.doc("users/alice/public/profile").update({ onlineWins: 99, updatedAt: pastTs() }));
    await assertFails(alice.doc("users/alice/public/profile").set(validProfile({ email: "a@b.com" })));
    await assertFails(alice.doc("users/alice/public/profile").set(validProfile({ createdAt: futureTs() })));
  } finally {
    await env.cleanup();
  }
});

test("Private matches: owner CRUD works, cross-user read/write, invalid enum, ghost field denied", async () => {
  const env = await createEnv();
  try {
    const alice = env.authenticatedContext("alice").firestore();
    const bob = env.authenticatedContext("bob").firestore();
    const unauth = env.unauthenticatedContext().firestore();

    await assertSucceeds(alice.doc("users/alice/matches/m_001").set(validMatch()));
    await assertSucceeds(alice.collection("users/alice/matches").get());
    await assertFails(bob.doc("users/alice/matches/m_001").get());
    await assertFails(bob.collection("users/alice/matches").get());
    await assertFails(unauth.doc("users/alice/matches/m_001").get());
    await assertFails(alice.doc("users/alice/matches/m_002").set(validMatch({ categoryName: "TOURNAMENT" })));
    await assertFails(alice.doc("users/alice/matches/m_003").set(validMatch({ extra: true })));
    await assertFails(alice.doc("users/alice/matches/m_004").set(validMatch({ boardSnapshot: "BAD" })));
    await assertFails(alice.doc("users/alice/matches/m_005").set(validMatch({ createdAt: futureTs() })));
    await assertSucceeds(
      alice.doc("users/alice/matches/m_001").update({ outcomeName: "DRAW", updatedAt: pastTs() })
    );
    await assertSucceeds(alice.doc("users/alice/matches/m_001").delete());
  } finally {
    await env.cleanup();
  }
});

test("Rooms: create, join, turn-based moves, finish lock, abandon, invalid room code", async () => {
  const env = await createEnv();
  try {
    const alice = env.authenticatedContext("alice").firestore();
    const bob = env.authenticatedContext("bob").firestore();
    const carol = env.authenticatedContext("carol").firestore();

    const baseCreated = pastTs(5000);
    await assertFails(alice.doc("rooms/bad").set(validWaitingRoom("alice")));
    await assertSucceeds(alice.doc("rooms/AB23CD").set(validWaitingRoom("alice", { createdAt: baseCreated, updatedAt: baseCreated })));

    // Alice cannot join her own room
    await assertFails(
      alice.doc("rooms/AB23CD").update({
        guestUid: "alice",
        guestName: "Alice",
        status: "playing",
        memberUids: ["alice", "alice"],
        updatedAt: pastTs(3000),
      })
    );

    // Public room matchmaking query succeeds
    await assertSucceeds(
      bob.collection("rooms").where("status", "==", "waiting").where("publicRoom", "==", true).get()
    );

    // Bob joins
    await assertSucceeds(
      bob.doc("rooms/AB23CD").update({
        guestUid: "bob",
        guestName: "Bob",
        status: "playing",
        memberUids: ["alice", "bob"],
        updatedAt: pastTs(3000),
      })
    );

    // Carol cannot join or read active room
    await assertFails(carol.doc("rooms/AB23CD").get());
    await assertFails(
      carol.doc("rooms/AB23CD").update({
        guestUid: "carol",
        guestName: "Carol",
        status: "playing",
        memberUids: ["alice", "carol"],
        updatedAt: pastTs(2000),
      })
    );

    // Bob cannot move out of turn (X goes first = alice)
    await assertFails(
      bob.doc("rooms/AB23CD").update({
        board: "O........",
        currentTurn: "X",
        moveCount: 1,
        updatedAt: pastTs(2000),
      })
    );

    // Alice moves X at index 0
    await assertSucceeds(
      alice.doc("rooms/AB23CD").update({
        board: "X........",
        currentTurn: "O",
        moveCount: 1,
        updatedAt: pastTs(2000),
      })
    );

    // Bob moves O at index 4
    await assertSucceeds(
      bob.doc("rooms/AB23CD").update({
        board: "X...O....",
        currentTurn: "X",
        moveCount: 2,
        updatedAt: pastTs(1500),
      })
    );

    // Alice marks finished
    await assertSucceeds(
      alice.doc("rooms/AB23CD").update({
        board: "XXX.OO...",
        currentTurn: "O",
        moveCount: 3,
        status: "finished",
        outcome: "WIN_X",
        winnerUid: "alice",
        winningLine: "0,1,2",
        updatedAt: pastTs(1000),
      })
    );

    // Terminal state lock: no further moves or abandons
    await assertFails(
      bob.doc("rooms/AB23CD").update({
        board: "XXXOOOX..",
        currentTurn: "X",
        moveCount: 4,
        updatedAt: pastTs(500),
      })
    );
    await assertFails(
      alice.doc("rooms/AB23CD").update({
        status: "abandoned",
        updatedAt: pastTs(500),
      })
    );

    // Private room cannot be scraped via public matchmaking query
    await assertSucceeds(
      alice.doc("rooms/PRIV99").set(validWaitingRoom("alice", { publicRoom: false, createdAt: baseCreated, updatedAt: baseCreated }))
    );
    const publicSnap = await assertSucceeds(
      carol.collection("rooms").where("status", "==", "waiting").where("publicRoom", "==", true).get()
    );
    assert.equal(publicSnap.docs.some((d) => d.id === "PRIV99"), false);

    // Carol cannot list private rooms
    await assertFails(carol.collection("rooms").where("status", "==", "waiting").get());
  } finally {
    await env.cleanup();
  }
});

test("Global deny fallback blocks undeclared collections", async () => {
  const env = await createEnv();
  try {
    const alice = env.authenticatedContext("alice").firestore();
    await assertFails(alice.doc("admin/config").get());
    await assertFails(alice.doc("admin/config").set({ x: 1 }));
  } finally {
    await env.cleanup();
  }
});

test("Rooms: host can delete waiting room and member can abandon playing room", async () => {
  const env = await createEnv();
  try {
    const alice = env.authenticatedContext("alice").firestore();
    const bob = env.authenticatedContext("bob").firestore();
    const baseCreated = pastTs(4000);

    // Host deletes waiting room
    await assertSucceeds(
      alice.doc("rooms/DEL123").set(validWaitingRoom("alice", { createdAt: baseCreated, updatedAt: baseCreated }))
    );
    await assertFails(bob.doc("rooms/DEL123").delete());
    await assertSucceeds(alice.doc("rooms/DEL123").delete());

    // Member abandons playing room with forfeit winnerUid
    await assertSucceeds(
      alice.doc("rooms/ABN456").set(validWaitingRoom("alice", { createdAt: baseCreated, updatedAt: baseCreated }))
    );
    await assertSucceeds(
      bob.doc("rooms/ABN456").update({
        guestUid: "bob",
        guestName: "Bob",
        status: "playing",
        memberUids: ["alice", "bob"],
        updatedAt: pastTs(3000),
      })
    );
    await assertSucceeds(
      alice.doc("rooms/ABN456").update({
        status: "abandoned",
        outcome: "WIN_O",
        winnerUid: "bob",
        updatedAt: pastTs(2000),
      })
    );
    // Cannot modify after abandon
    await assertFails(
      bob.doc("rooms/ABN456").update({
        board: "O........",
        currentTurn: "X",
        moveCount: 1,
        updatedAt: pastTs(1000),
      })
    );
  } finally {
    await env.cleanup();
  }
});
