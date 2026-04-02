<template>
  <v-dialog
    v-model="dialog"
    persistent
    width="1000"
    max-width="1000"
    content-class="shift-dialog"
  >
    <v-card>
      <v-card-title>
        <span class="headline">New Shift</span>
      </v-card-title>
      <v-card-text>
        <v-form ref="form" lazy-validation>
          <v-row>
            <v-col cols="12" md="6">
              <VueCtkDateTimePicker
                id="startTimeInput"
                v-model="shift.startTime"
                format="YYYY-MM-DDTHH:mm:ssZ"
                label="*Start Time"
              ></VueCtkDateTimePicker>
            </v-col>
            <v-col cols="12" md="6">
              <VueCtkDateTimePicker
                id="endTimeInput"
                v-model="shift.endTime"
                format="YYYY-MM-DDTHH:mm:ssZ"
                label="*End Time"
              ></VueCtkDateTimePicker>
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field
                label="*Participants Limit"
                :rules="[
                  (v) =>
                    isNumberValid(v) ||
                    'Participants limit must be a positive number',
                  (v) =>
                    isNumberValid(v) ||
                    'Participants limit must be a positive number',
                ]"
                required
                v-model="shift.participantsLimit"
                data-cy="participantsLimitInput"
              ></v-text-field>
            </v-col>
            <v-col cols="12" md="6">
              <v-text-field
                label="*Location"
                :rules="[
                  (v) => !!v || 'Location is required',
                  (v) =>
                    !v ||
                    v.length <= 200 ||
                    'Location must be at most 200 characters',
                  (v) =>
                    !v ||
                    v.length >= 20 ||
                    'Location must be at least 20 characters',
                ]"
                required
                v-model="shift.location"
                data-cy="locationInput"
              ></v-text-field>
            </v-col>
          </v-row>
        </v-form>
      </v-card-text>
      <v-card-actions>
        <v-spacer></v-spacer>
        <v-btn color="blue darken-1" @click="$emit('close-dialog')">
          Close
        </v-btn>
        <v-btn
          :disabled="!canSave"
          color="blue darken-1"
          @click="createShift"
          data-cy="saveShift"
        >
          Save
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<script lang="ts">
import { Vue, Component, Prop, Model } from 'vue-property-decorator';
import Shift from '@/models/shift/Shift';
import RemoteServices from '@/services/RemoteServices';
import VueCtkDateTimePicker from 'vue-ctk-date-time-picker';
import 'vue-ctk-date-time-picker/dist/vue-ctk-date-time-picker.css';

Vue.component('VueCtkDateTimePicker', VueCtkDateTimePicker);

@Component
export default class ShiftDialog extends Vue {
  @Model('dialog', Boolean) dialog!: boolean;
  @Prop({ type: Number, required: true }) readonly activityId!: number;

  shift: Shift = new Shift();

  isNumberValid(value: any) {
    if (!/^\d+$/.test(String(value))) return false;
    return parseInt(value, 10) > 0;
  }

  get canSave(): boolean {
    return (
      !!this.shift.startTime &&
      !!this.shift.endTime &&
      !!this.shift.location &&
      this.isNumberValid(this.shift.participantsLimit) &&
      this.shift.location.length >= 20 &&
      this.shift.location.length <= 200
    );
  }

  async createShift() {
    if ((this.$refs.form as Vue & { validate: () => boolean }).validate()) {
      try {
        const result = await RemoteServices.createShift(
          this.activityId,
          this.shift,
        );
        this.$emit('shift-created', result);
      } catch (error) {
        await this.$store.dispatch('error', error);
      }
    }
  }
}
</script>

<style scoped lang="scss">
::v-deep .shift-dialog {
  margin: 0 auto !important;
  max-height: 94vh !important;
}

::v-deep .v-dialog {
  overflow: visible !important;
}

::v-deep .shift-dialog .v-card {
  overflow: visible !important;
}

::v-deep .shift-dialog .v-card__text {
  overflow: visible !important;
}

::v-deep .shift-dialog .ctk-date-time-picker {
  z-index: 30;
}

::v-deep .shift-dialog .ctk-date-time-picker .vdatetime-popup {
  z-index: 40;
}
</style>
