import { type Measurement, volumeLitres } from "./geometry"
import { useLengthInput } from "./MeasureUnit"
import { formatLitres, formatMeasure, type LengthUnit } from "./units"

export default function Results({
  value,
  measuredHeight,
  unit,
}: {
  value: Measurement
  measuredHeight?: number
  unit: LengthUnit
}) {
  const height = useLengthInput(measuredHeight, unit)
  const litres = volumeLitres(value.area, height.cm)
  return (
    <section
      className="grid gap-4 rounded-2xl border border-[var(--border)] bg-[var(--surface-raised)] p-4"
      aria-label="Measurement results"
    >
      <h3 className="text-lg font-semibold">Estimated measurements</h3>
      <dl className="grid grid-cols-2 gap-3">
        {value.length !== undefined && (
          <div>
            <dt>Length</dt>
            <dd className="font-semibold">{formatMeasure(value.length, unit)}</dd>
          </div>
        )}
        {value.width !== undefined && (
          <div>
            <dt>Width</dt>
            <dd className="font-semibold">{formatMeasure(value.width, unit)}</dd>
          </div>
        )}
        <div className="col-span-2">
          <dt>Base area</dt>
          <dd className="text-2xl font-semibold">{formatMeasure(value.area, unit, 2)}</dd>
        </div>
      </dl>
      <label>
        Height ({unit})
        <input
          className="app-input"
          type="number"
          min="0"
          step="any"
          inputMode="decimal"
          placeholder="Optional"
          value={height.text}
          onChange={(e) => height.setText(e.target.value)}
        />
      </label>
      <p className="text-sm">
        For a box or a shape with the same cross-section from bottom to top.
      </p>
      {litres !== null && (
        <p role="status">
          <strong>Volume</strong> {formatMeasure(litres * 1000, unit, 3)} · {formatLitres(litres)}
        </p>
      )}
    </section>
  )
}
