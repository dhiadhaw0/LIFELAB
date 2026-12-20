"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { Pencil, Wrench } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { ConfirmButton } from "@/components/common/confirm-button";
import { EmptyState } from "@/components/common/empty-state";
import { FormAlert } from "@/components/common/form-alert";
import { SelectField } from "@/components/common/select-field";
import { TextField } from "@/components/common/text-field";
import { Button } from "@/components/ui/button";
import { isApiError } from "@/lib/api/errors";
import { formatMoney } from "../format";
import { useProjectParts } from "../hooks";
import { blankToUndefined, materialSchema, moneyOrUndefined, type MaterialFormValues } from "../schemas";
import type { Material, MaterialInput, Project } from "../types";

function MaterialForm({
  initial,
  submitLabel,
  pending,
  error,
  onSubmit,
  onCancel,
}: {
  initial?: Material;
  submitLabel: string;
  pending: boolean;
  error: unknown;
  onSubmit: (input: MaterialInput) => void;
  onCancel?: () => void;
}) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<MaterialFormValues>({
    resolver: zodResolver(materialSchema),
    defaultValues: {
      kind: initial?.kind ?? "MATERIAL",
      name: initial?.name ?? "",
      quantity: initial?.quantity ?? "",
      cost: initial?.cost !== undefined ? String(initial.cost) : "",
    },
  });

  return (
    <form
      noValidate
      className="space-y-3"
      onSubmit={handleSubmit((v) => {
        onSubmit({
          kind: v.kind,
          name: v.name,
          quantity: blankToUndefined(v.quantity),
          cost: moneyOrUndefined(v.cost),
          acquired: initial?.acquired,
        });
        if (!initial) reset({ kind: v.kind, name: "", quantity: "", cost: "" });
      })}
    >
      {error != null && <FormAlert>{isApiError(error) ? error.message : "Could not save. Please try again."}</FormAlert>}
      <div className="grid gap-3 sm:grid-cols-2">
        <SelectField label="Type" {...register("kind")}>
          <option value="MATERIAL">Material</option>
          <option value="TOOL">Tool</option>
        </SelectField>
        <TextField label="Name" autoComplete="off" error={errors.name?.message} {...register("name")} />
        <TextField label="Quantity (optional)" autoComplete="off" error={errors.quantity?.message} {...register("quantity")} />
        <TextField label="Cost (optional)" inputMode="decimal" autoComplete="off" error={errors.cost?.message} {...register("cost")} />
      </div>
      <div className="flex gap-2">
        <Button type="submit" size="sm" disabled={pending}>
          {submitLabel}
        </Button>
        {onCancel && (
          <Button type="button" size="sm" variant="ghost" onClick={onCancel}>
            Cancel
          </Button>
        )}
      </div>
    </form>
  );
}

function MaterialRow({ project, item }: { project: Project; item: Material }) {
  const { updateMaterial, deleteMaterial } = useProjectParts(project.id);
  const [editing, setEditing] = useState(false);
  const busy = updateMaterial.isPending || deleteMaterial.isPending;

  if (editing) {
    return (
      <li className="rounded-2xl bg-card p-4 shadow-soft ring-1 ring-border">
        <MaterialForm
          initial={item}
          submitLabel="Save item"
          pending={updateMaterial.isPending}
          error={updateMaterial.error}
          onSubmit={(input) => updateMaterial.mutate({ materialId: item.id, input }, { onSuccess: () => setEditing(false) })}
          onCancel={() => setEditing(false)}
        />
      </li>
    );
  }

  return (
    <li className="flex flex-wrap items-center gap-x-3 gap-y-1 rounded-2xl bg-card px-4 py-3 shadow-soft ring-1 ring-border">
      <input
        type="checkbox"
        id={`material-${item.id}`}
        checked={item.acquired}
        disabled={busy}
        onChange={(e) =>
          updateMaterial.mutate({
            materialId: item.id,
            input: { kind: item.kind, name: item.name, quantity: item.quantity, cost: item.cost, acquired: e.target.checked },
          })
        }
        className="size-5 shrink-0 accent-terracotta"
      />
      <label htmlFor={`material-${item.id}`} className="min-w-0 flex-1">
        <span className={item.acquired ? "text-muted-foreground line-through" : "font-medium"}>{item.name}</span>
        <span className="sr-only">{item.acquired ? " (already have it)" : " (still needed)"}</span>
        {item.quantity && <span className="ml-2 text-sm text-muted-foreground">{item.quantity}</span>}
      </label>
      {item.cost !== undefined && <span className="text-sm tabular-nums">{formatMoney(item.cost, project.budgetCurrency)}</span>}
      <span className="flex gap-1">
        <Button type="button" size="sm" variant="ghost" aria-label={`Edit ${item.name}`} onClick={() => setEditing(true)}>
          <Pencil aria-hidden />
        </Button>
        <ConfirmButton size="sm" label="Delete" confirmLabel="Yes, delete" disabled={busy} onConfirm={() => deleteMaterial.mutate(item.id)} />
      </span>
      {(updateMaterial.isError || deleteMaterial.isError) && (
        <div className="w-full">
          <FormAlert>Could not update that item. Please try again.</FormAlert>
        </div>
      )}
    </li>
  );
}

/** Materials to buy or use and tools to have at hand, with what they cost against the estimated budget. */
export function MaterialsPanel({ project }: { project: Project }) {
  const { addMaterial } = useProjectParts(project.id);
  const materials = project.materials.filter((m) => m.kind === "MATERIAL");
  const tools = project.materials.filter((m) => m.kind === "TOOL");

  return (
    <section aria-label="Materials and tools" className="space-y-4">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="font-heading text-2xl font-semibold">Materials and tools</h2>
        <p className="text-sm text-muted-foreground">
          {project.materialsCost > 0 && <>Listed cost {formatMoney(project.materialsCost, project.budgetCurrency)}</>}
          {project.materialsCost > 0 && project.estimatedBudget !== undefined && " of "}
          {project.estimatedBudget !== undefined && (
            <>
              {project.materialsCost === 0 && "Budget "}
              {formatMoney(project.estimatedBudget, project.budgetCurrency)}
            </>
          )}
        </p>
      </div>

      {project.materials.length === 0 ? (
        <EmptyState icon={<Wrench />} title="Nothing listed yet" description="Note what you need to buy or have at hand. Tick items off once you have them." />
      ) : (
        <div className="grid gap-5 lg:grid-cols-2">
          {[
            { label: "Materials", items: materials },
            { label: "Tools", items: tools },
          ].map(
            (group) =>
              group.items.length > 0 && (
                <div key={group.label} className="space-y-2">
                  <h3 className="text-sm font-medium text-muted-foreground">{group.label}</h3>
                  <ul className="space-y-2" aria-label={group.label}>
                    {group.items.map((m) => (
                      <MaterialRow key={m.id} project={project} item={m} />
                    ))}
                  </ul>
                </div>
              ),
          )}
        </div>
      )}

      <div className="rounded-3xl bg-card p-5 shadow-soft ring-1 ring-border">
        <MaterialForm submitLabel="Add item" pending={addMaterial.isPending} error={addMaterial.error} onSubmit={(input) => addMaterial.mutate(input)} />
      </div>
    </section>
  );
}
