<template>
  <v-dialog v-model="dialog" persistent width="800">
    <v-card>
      <v-card-title>
        <span class="headline">
          {{
            editParticipation && editParticipation.id === null
              ? 'Create Participation'
              : 'Your Rating'
          }}
        </span>
      </v-card-title>
      <v-card-text>
        <v-form ref="form" lazy-validation>
          <v-row>
            <v-col cols="12" class="d-flex align-center">
              <v-text-field
                label="Rating"
                :rules="[(v) => isNumberValid(v) || 'Rating between 1 and 5']"
                v-model="editParticipation.memberRating"
                data-cy="participantsNumberInput"
              ></v-text-field>
            </v-col>
            <v-col cols="12">
              <v-textarea
                label="Review"
                v-model="editParticipation.memberReview"
                :rules="[(v) => !!v || 'Review is required']"
                data-cy="participantsReviewInput"
                auto-grow
                rows="1"
              ></v-textarea>
            </v-col>
          </v-row>
          <v-row>
            <v-col cols="12">
              <v-select
                v-model="selectedShiftId"
                :items="formattedShifts"
                item-text="label"
                item-value="id"
                label="*Select Shift to Participate"
                required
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
          color="primary"
          dark
          variant="text"
          @click="$emit('close-participation-dialog')"
        >
          Close
        </v-btn>
        <v-btn
          v-if="isReviewValid && isRatingValid"
          color="primary"
          dark
          variant="text"
          @click="createUpdateParticipation"
          data-cy="createParticipation"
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
import Participation from '@/models/participation/Participation';
import Shift from '@/models/shift/Shift';

@Component({
  methods: { ISOtoString },
})
export default class ParticipationSelectionDialog extends Vue {
  @Model('dialog', Boolean) dialog!: boolean;
  @Prop({ type: Participation, required: true })
  readonly participation!: Participation;
  @Prop({ type: Array, required: true })
  readonly shiftIds!: number[];

  participations: Participation[] = [];
  editParticipation: Participation = new Participation();
  rawShifts: Shift[] = [];
  selectedShiftId: number | null = null;

  @Watch('dialog', { immediate: true })
  async onDialogOpened(val: boolean) {
    if (val) {
      this.editParticipation = new Participation(this.participation);
      this.selectedShiftId = this.editParticipation.shiftId
        ? this.editParticipation.shiftId
        : this.shiftIds.length
          ? this.shiftIds[0]
          : null;
      this.participations = await RemoteServices.getActivityParticipations(
        this.editParticipation.activityId,
      );
      if (this.editParticipation.activityId) {
        await this.getShifts();
      }
    }
  }

  getShiftParticipationsCount(shift: Shift) {
    return this.participations.filter((participation) => participation.shiftId === shift.id).length;
  }

  isShiftSelectable(shift: Shift): boolean {
    return shift.participantsLimit > this.getShiftParticipationsCount(shift);
  }

  async getShifts() {
    try {
      this.rawShifts = await RemoteServices.getShiftsByActivity(
        this.editParticipation.activityId!,
      ).then((shifts) =>
        shifts.filter((shift) =>
          this.shiftIds.includes(shift.id!) &&
          this.isShiftSelectable(shift),
        ),
      );
    } catch (error) {
      await this.$store.dispatch('error', error);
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

  get isReviewValid(): boolean {
    return (
      !this.editParticipation.memberReview ||
      (this.editParticipation.memberReview.length >= 10 &&
        this.editParticipation.memberReview.length < 100)
    );
  }

  get isRatingValid(): boolean {
    return (
      !this.editParticipation.memberRating ||
      (this.editParticipation.memberRating >= 1 &&
        this.editParticipation.memberRating <= 5)
    );
  }

  isNumberValid(value: any) {
    if (value === null || value === undefined || value === '') return true;
    if (!/^\d+$/.test(value)) return false;
    const parsedValue = parseInt(value);
    return parsedValue >= 1 && parsedValue <= 5;
  }

  async createUpdateParticipation() {
    if ((this.$refs.form as Vue & { validate: () => boolean }).validate()) {
      try {
        if (this.editParticipation.id !== null) {
          const result = await RemoteServices.updateParticipationMember(
            this.editParticipation.id,
            this.editParticipation,
          );
          this.$emit('save-participation', result);
        } else {
          if (!this.editParticipation.enrollmentId || !this.selectedShiftId) {
            await this.$store.dispatch(
              'error',
              'Select one shift before saving participation',
            );
            return;
          }

          const participationToCreate = new Participation(this.editParticipation);
          participationToCreate.shiftId = this.selectedShiftId;

          const createdParticipation = await RemoteServices.createParticipation(
            this.selectedShiftId,
            this.editParticipation.enrollmentId,
            participationToCreate,
          );
          this.$emit('save-participation', createdParticipation);
        }
        this.$emit('close-participation-dialog');
      } catch (error) {
        await this.$store.dispatch('error', error);
      }
    }
  }
}
</script>

<style scoped lang="scss"></style>
