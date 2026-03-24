<template>
  <v-dialog v-model="dialog" persistent width="800">
    <v-card>
      <v-card-title>
        <span class="headline">
          {{
            editEnrollment && editEnrollment.id === null
              ? 'New Application'
              : 'Edit Application'
          }}
        </span>
      </v-card-title>
      <v-card-text>
        <v-form ref="form" lazy-validation>
          <v-row>
            <v-col cols="12">
              <v-textarea
                label="*Motivation"
                :rules="[(v) => !!v || 'Motivation is required']"
                required
                v-model="editEnrollment.motivation"
                data-cy="motivationInput"
                auto-grow
                rows="1"
              ></v-textarea>
            </v-col>

            <v-col cols="12">
              <v-select
                v-model="editEnrollment.shiftIds"
                :items="formattedShifts"
                item-text="label"
                item-value="id"
                label="*Select Shifts"
                :rules="[
                  (v) =>
                    (v && v.length > 0) ||
                    'At least one shift must be selected',
                  (v) =>
                    !hasOverlappingShifts(v) ||
                    'Selected shifts cannot have overlapping time periods',
                ]"
                required
                multiple
                chips
                deletable-chips
                clearable
                :menu-props="{ offsetY: true, nudgeBottom: 25 }"
                data-cy="shiftOptions"
              ></v-select>
            </v-col>
          </v-row>
        </v-form>
      </v-card-text>


      <v-card-actions>
        <v-spacer></v-spacer>
        <v-btn
          color="blue-darken-1"
          variant="text"
          @click="$emit('close-enrollment-dialog')"
        >
          Close
        </v-btn>
        <v-btn
          v-if="canSave"
          color="blue-darken-1"
          variant="text"
          @click="updateEnrollment"
          data-cy="saveEnrollment"
        >
          Save
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>
<script lang="ts">
import { Vue, Component, Prop, Model, Watch } from 'vue-property-decorator';
import RemoteServices from '@/services/RemoteServices';
import { ISOtoString } from '@/services/ConvertDateService';
import Enrollment from '@/models/enrollment/Enrollment';

@Component({
  methods: { ISOtoString },
})
export default class EnrollmentDialog extends Vue {
  @Model('dialog', Boolean) dialog!: boolean;
  @Prop({ type: Enrollment, required: true }) readonly enrollment!: Enrollment;

  editEnrollment: Enrollment = new Enrollment();
  rawShifts: any[] = [];

  @Watch('dialog', { immediate: true })
  async onDialogOpened(val: boolean) {
    if (val) {
      this.editEnrollment = new Enrollment(this.enrollment);
      if (this.editEnrollment.activityId) {
        await this.getShifts();
      }
    }
  }

  get formattedShifts() {
    return this.rawShifts.map((shift) => ({
      id: shift.id,
      label: `${shift.location}: ${ISOtoString(
        shift.startTime,
      )} → ${ISOtoString(shift.endTime)}`,
    }));
  }

  get canSave(): boolean {
    return (
      !!this.editEnrollment.motivation &&
      this.editEnrollment.motivation.length >= 10 &&
      this.editEnrollment.shiftIds &&
      this.editEnrollment.shiftIds.length > 0 &&
      !this.hasOverlappingShifts(this.editEnrollment.shiftIds)
    );
  }

  hasOverlappingShifts(shiftIds: number[]): boolean {
    if (!shiftIds || shiftIds.length <= 1) return false;

    const selectedShifts = this.rawShifts
      .filter((shift) => shiftIds.includes(shift.id))
      .map((shift) => ({
        startTime: new Date(shift.startTime).getTime(),
        endTime: new Date(shift.endTime).getTime(),
      }))
      // Ordena os turnos por ordem cronológica (startTime)
      .sort((a, b) => a.startTime - b.startTime);

    // Percorre a lista e verifica se o fim do turno atual sobrepõe o início do turno seguinte
    for (let i = 0; i < selectedShifts.length - 1; i++) {
      if (selectedShifts[i].endTime > selectedShifts[i + 1].startTime) {
        return true;
      }
    }

    return false;
  }

  async getShifts() {
    try {
      this.rawShifts = await RemoteServices.getShiftsByActivity(
        this.editEnrollment.activityId!,
      );
    } catch (error) {
      await this.$store.dispatch('error', error);
    }
  }

  async updateEnrollment() {
    //editar
    if (
      this.editEnrollment.id !== null &&
      (this.$refs.form as Vue & { validate: () => boolean }).validate()
    ) {
      try {
        const result = await RemoteServices.editEnrollment(
          this.editEnrollment.id,
          this.editEnrollment,
        );
        this.$emit('update-enrollment', result);
      } catch (error) {
        await this.$store.dispatch('error', error);
      }
    }
    //criar
    else if (
      this.editEnrollment.activityId !== null &&
      (this.$refs.form as Vue & { validate: () => boolean }).validate()
    ) {
      try {
        const result = await RemoteServices.createEnrollment(
          this.editEnrollment,
        );
        this.$emit('save-enrollment', result);
      } catch (error) {
        await this.$store.dispatch('error', error);
      }
    }
  }
}

</script>

<style scoped lang="scss"></style>
