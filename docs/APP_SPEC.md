# PackStride (`io.appfactory.packstride`) — Product & Engineering Spec

- **Slug**: `pack-stride`
- **Cluster**: Travel, Outdoor & Ultralight Gear Utility
- **Tagline**: Ultralight travel & backpacking gear weight optimizer, carry-on limit validator & smart packing matrix.
- **Primary ASO Keyword**: `backpacking gear weight calculator offline`
- **Secondary ASO Keywords**: `packing list app offline no ads`, `lighterpack android offline`, `carry on luggage weight tracker`, `ultralight hiking gear list`

## Design Archetype & Visual Identity
Topographic Alpine Field-Guide — contour-line vector headers, warm limestone (#F5F4F0) / alpine slate (#111618) surfaces, signal rescue-yellow (#EAB308) & pine-teal (#0F766E) accents, rugged geometric headings + monospace gram/oz counters, and tactile spring check-off physics.

## Native Android Superpower
Glance Widget ('Active Trip Packing Progress & Base Weight') + App Shortcuts ('New Trip', 'Quick Add Gear') + Share Target / Export to Markdown & LighterPack CSV.

## Core Hardware / Algorithmic Engine
Pure-Kotlin Weight & Packing Matrix Engine (grams/oz/lb/kg unit engine, Base Weight vs. Worn vs. Consumable classifier, Airline Carry-On/Checked weight limit presets, Kit A/B gram-shave diff calculator, LighterPack-compatible CSV parser/serializer) + Room DB.

## Free Tier Features (Generous, 100% Offline, Zero Ads)
- Reusable Master Gear Locker with gram/oz/lb/kg weights, category tags, and Base / Worn / Consumable classification
- Interactive stacked-bar Category Weight Breakdown chart (Base Weight, Total Pack Weight, Skin-Out Weight)
- Unlimited offline Trip Packing Checklists with tap-to-pack progress rings and quick quantity counters
- Bundled starter templates (Weekend Carry-On, 3-Season Overnight Hike, Digital Nomad Tech Kit)
- Export clean shareable Markdown & plain-text packing lists offline

## Pro Tier Features (Local `Free <-> Pro Preview` Toggle via `EntitlementRepository`)
- Airline Carry-On & Checked Baggage Weight Validator (40+ bundled global airline kg/lb limits with instant overweight alerts)
- 'Shave Grams' Kit A vs. Kit B Swap Simulator (visually compare lighter gear swaps and net grams/oz saved)
- Multi-Person Group Gear Split (assign shared tent/stove/first-aid items across hikers and balance per-person load)
- LighterPack-Compatible CSV Import/Export + Printable Visual Gear-Grid PNG & PDF Trip Manifest

## Required Maestro E2E Flows
- `.maestro/launch-and-create-trip.yaml`
- `.maestro/gear-locker-and-weight-chart.yaml`
- `.maestro/pro-preview-and-airline-validator.yaml`
