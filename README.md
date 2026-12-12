# Orbitz

Orbitz is a desktop gravity simulator built with Java and JavaFX. It starts with the Sun and eight planets, pulls their current position and velocity data from NASA JPL Horizons, and then lets the simulation run forward using Newtonian gravity.

I started this project because I wanted to see orbital mechanics play out instead of only reading the equations. It has grown into a place for me to work through numerical integration, API data, JavaFX rendering, and the practical tradeoffs that come with running a physics simulation in real time.

**Zoomed to show inner planets only**
<img width="1912" height="1144" alt="orbitz-ss-inner-planets-only" src="https://github.com/user-attachments/assets/cd73db55-023a-41ce-b119-1d250b9a94d6" />

**Zoomed to show all planets**
<img width="1912" height="1144" alt="orbitz-ss-all-planets" src="https://github.com/user-attachments/assets/14b0bac4-16e7-4eda-a5f5-3771783585f1" />


## What it can do

- Load current Solar System state vectors from the [JPL Horizons API](https://ssd-api.jpl.nasa.gov/doc/horizons.html)
- Simulate gravitational interaction between multiple bodies
- Step the simulation with Velocity Verlet or fourth-order Runge-Kutta (RK4)
- Speed up time from the UI; the default `1.0x` setting represents about one simulated Earth year per real minute
- Pan and zoom around the simulation
- Draw orbital trails as bodies move
- Add and remove custom celestial bodies
- Edit body mass, display color, visibility, and whether a body participates in gravity calculations

## Built with

- Java 21
- JavaFX and FXML
- Maven
- `org.json`
- NASA JPL Horizons data

## Running it locally

You will need:

- JDK 21 or newer
- Maven 3.9+
- An internet connection when the app starts, since the initial Solar System data comes from JPL Horizons

Clone the repository and run:

```bash
git clone https://github.com/Jason-Newell/Orbitz.git
cd Orbitz
mvn clean javafx:run
```

The app opens in a large desktop window. Use the mouse wheel to zoom and click-drag the simulation area to pan. The controls on the right let you start or stop time, change the simulation speed, and manage the bodies in the scene.

## How the simulation works

Each body stores its mass, position, and velocity as three-dimensional vectors. On every simulation step, Orbitz calculates the pairwise gravitational acceleration between included bodies and advances their state with the selected integration method.

Large amounts of simulated time are divided into substeps of no more than one hour. This helps keep the system more stable while still allowing the visualization to move much faster than real time.

The JPL data is used only to create the starting state. After that, Orbitz runs its own Newtonian N-body simulation; it is not continuously tracking Horizons predictions.

## Project structure

```text
src/main/java/com/jasondreamsofcode/
├── model/       # Physics state, vectors, bodies, integrators, and Horizons client
├── viewmodel/   # JavaFX controllers and UI behavior
└── App.java     # Application entry point

src/main/resources/com/jasondreamsofcode/view/
└── *.fxml       # JavaFX layouts
```

## Current limitations

Orbitz is a learning project, not an astronomy or mission-planning tool. A few important limitations are:

- The physics model uses point masses and Newtonian gravity. It does not account for relativity, collisions, body rotation, or non-gravitational forces.
- The visual sizes of the Sun and planets are exaggerated so they remain visible at Solar System scale.
- Startup depends on the availability and response format of the JPL Horizons API.
- Input validation and error handling still need work.
- Automated test coverage is not in place yet.

## What I want to add next

- Save and reopen simulation scenarios
- Separate the built-in Solar System setup from custom simulations
- Add deterministic physics and parser tests
- Improve startup and API error messages
- Let the user choose the integration method in the UI
- Show more useful live measurements for selected bodies

## Why this project is in my portfolio

Orbitz brings together several areas I wanted to get better at: object-oriented design, numerical methods, API integration, event-driven desktop UI work, and performance-aware rendering. It has also made me think more carefully about testing systems that depend on time, floating-point calculations, and external data.

The project is still evolving, and the open limitations above are part of what I am working through rather than features I want to hide.
