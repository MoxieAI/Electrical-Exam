// The scenes of the film, and which of them each cut uses (in order).
import scene1 from './scene1.js';
import scene2 from './scene2.js';
import scene3 from './scene3.js';
import scene4 from './scene4.js';
import scene5 from './scene5.js';
import groundRules from './house/01-ground-rules.js';
import service from './house/02-service.js';
import grounding from './house/03-grounding.js';
import branchCircuits from './house/04-branch-circuits.js';
import wiringMethods from './house/05-wiring-methods.js';
import devices from './house/06-devices.js';
import loads from './house/07-loads.js';
import beyondWalls from './house/08-beyond-walls.js';
import intertwined from './house/09-intertwined.js';

// The residential walk-through: one house, from the pole to the last receptacle.
export const HOUSE_CHAPTERS = [groundRules, service, grounding, branchCircuits, wiringMethods, devices, loads, beyondWalls, intertwined];

export const CUT_SCENES = {
  full: [scene1, scene2, scene3, scene4, ...HOUSE_CHAPTERS, scene5],
  short: [scene1, scene2, scene3, scene4, scene5],
};
