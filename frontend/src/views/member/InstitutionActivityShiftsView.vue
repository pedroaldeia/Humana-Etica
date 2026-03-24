<template>
  <v-card class="table">
    <div class="text-h3">{{ activity.name }}</div>
    <v-data-table
      :headers="headers"
      :items="shifts"
      :search="search"
      disable-pagination
      :hide-default-footer="true"
      :mobile-breakpoint="0"
      data-cy="activityShiftsTable"
    >
      <template v-slot:top>
        <v-card-title>
          <v-text-field
            v-model="search"
            append-icon="search"
            label="Search"
            class="mx-2"
          />
          <v-spacer />
          <v-btn
            color="primary"
            :disabled="!canCreateShift"
            dark
            @click="newShift"
            data-cy="newShift"
            >New Shift</v-btn
          >
          <v-btn
            color="primary"
            dark
            @click="getActivities"
            data-cy="getActivities"
            >Activities</v-btn
          >
        </v-card-title>
      </template>
    </v-data-table>
    <register-shift
      v-if="addShift && activity && activity.id !== null"
      v-model="addShift"
      :activity-id="activity.id"
      v-on:shift-created="onCreatedShift"
      v-on:close-dialog="onCloseDialog"
    />
  </v-card>
</template>

<script lang="ts">
import { Component, Vue } from 'vue-property-decorator';
import RemoteServices from '@/services/RemoteServices';
import Activity from '@/models/activity/Activity';
import Shift from '@/models/shift/Shift';
import ShiftDialog from '@/views/member/ShiftDialog.vue';

@Component({
  components: {
    'register-shift': ShiftDialog,
  },
})
export default class InstitutionActivityShiftsView extends Vue {
  activity: Activity | null = null;
  shifts: Shift[] = [];
  search: string = '';

  addShift: boolean = false;

  headers: object = [
    {
      text: 'Start Time',
      value: 'startTime',
      align: 'left',
      width: '25%',
    },
    {
      text: 'End Time',
      value: 'endTime',
      align: 'left',
      width: '25%',
    },
    {
      text: 'Participants Limit',
      value: 'participantsLimit',
      align: 'left',
      width: '20%',
    },
    {
      text: 'Location',
      value: 'location',
      align: 'left',
      width: '30%',
    },
  ];

  async created() {
    const selectedActivity = this.$store.getters.getActivity;
    if (selectedActivity !== null) {
      this.activity = selectedActivity;
    }

    if (this.activity !== null && this.activity.id !== null) {
      await this.$store.dispatch('loading');
      try {
        this.shifts = await RemoteServices.getShiftsByActivity(
          this.activity.id,
        );
      } catch (error) {
        await this.$store.dispatch('error', error);
      }
      await this.$store.dispatch('clearLoading');
    }
  }

  get canCreateShift(): boolean {
    return (
      this.activity !== null &&
      this.activity.id !== null &&
      this.activity.state == 'APPROVED'
    );
  }

  newShift() {
    this.addShift = true;
  }

  async onCreatedShift() {
    if (this.activity !== null && this.activity.id !== null) {
      this.shifts = await RemoteServices.getShiftsByActivity(this.activity.id);
    }
    this.addShift = false;
  }

  onCloseDialog() {
    this.addShift = false;
  }

  async getActivities() {
    await this.$store.dispatch('setActivity', null);
    this.$router.push({ name: 'institution-activities' }).catch(() => {});
  }
}
</script>

<style lang="scss" scoped>
.date-fields-container {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.date-fields-row {
  display: flex;
  gap: 16px;
  margin-top: 8px;
}
</style>
